import hashlib
import hmac
import json
import os
import re
import secrets
import sqlite3
import uuid
from datetime import datetime, timedelta, timezone
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import urlparse

DB_PATH = os.environ.get(
    "NOCTILUCA_DB_PATH",
    os.path.join(os.path.dirname(os.path.abspath(__file__)), "noctiluca.db"),
)
HOST = os.environ.get("NOCTILUCA_HOST", "0.0.0.0")
PORT = int(os.environ.get("NOCTILUCA_PORT", "8080"))
EMAIL_REGEX = re.compile(r"^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$")
HANDLE_REGEX = re.compile(r"^[A-Za-z0-9_.-]{3,24}$")

SEED_SITES = [
    (
        "site-assy-turgen",
        "Assy-Turgen Plateau",
        "Almaty Region, Kazakhstan",
        43.2258,
        77.8712,
        2,
        2750,
        "High-altitude Tien Shan alpine plateau hosting an astrophysical observatory with minimal horizon glow.",
    ),
    (
        "site-big-almaty-ridge",
        "Big Almaty Ridge",
        "Trans-Ili Alatau, Kazakhstan",
        43.0507,
        76.9850,
        3,
        2511,
        "Crisp alpine air above the city inversion layer with wide southern Milky Way exposure.",
    ),
    (
        "site-atacama-rim",
        "Atacama San Pedro Rim",
        "Antofagasta, Chile",
        -22.9087,
        -68.1997,
        1,
        2408,
        "Hyper-arid high desert plateau delivering over 300 photometric clear nights annually.",
    ),
    (
        "site-aoraki-mackenzie",
        "Aoraki Mackenzie Basin",
        "Canterbury, New Zealand",
        -43.9850,
        170.4640,
        1,
        1029,
        "Southern Hemisphere International Dark Sky Reserve renowned for Magellanic Cloud imaging.",
    ),
    (
        "site-la-palma",
        "Roque de los Muchachos",
        "La Palma, Spain",
        28.7636,
        -17.8947,
        1,
        2396,
        "Volcanic caldera rim sitting above the Atlantic trade-wind cloud deck.",
    ),
    (
        "site-alqueva",
        "Alqueva Lake Sanctuary",
        "Alentejo, Portugal",
        38.4267,
        -7.3765,
        2,
        210,
        "Protected Starlight Tourism Destination offering calm reservoir reflections and clear horizons.",
    ),
    (
        "site-jasper-preserve",
        "Jasper Dark Sky Preserve",
        "Alberta, Canada",
        52.8737,
        -118.0814,
        2,
        1062,
        "High-latitude Rocky Mountain preserve ideal for combined aurora and deep-sky sessions.",
    ),
    (
        "site-namibrand",
        "NamibRand Reserve",
        "Hardap, Namibia",
        -24.9400,
        15.9400,
        1,
        1000,
        "Gold-tier desert sanctuary with virtually zero artificial skyglow across 360 degrees.",
    ),
]


def utc_now_iso():
    return datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")


def get_connection():
    conn = sqlite3.connect(DB_PATH)
    conn.row_factory = sqlite3.Row
    conn.execute("PRAGMA foreign_keys = ON")
    return conn


def init_db():
    conn = get_connection()
    with conn:
        conn.executescript(
            """
            CREATE TABLE IF NOT EXISTS users (
                id TEXT PRIMARY KEY,
                email TEXT UNIQUE NOT NULL,
                password_hash TEXT NOT NULL,
                password_salt TEXT NOT NULL,
                display_name TEXT NOT NULL,
                observatory_handle TEXT UNIQUE NOT NULL,
                home_bortle INTEGER NOT NULL DEFAULT 5,
                primary_optics TEXT NOT NULL DEFAULT '',
                bio TEXT NOT NULL DEFAULT '',
                created_at TEXT NOT NULL
            );

            CREATE TABLE IF NOT EXISTS sessions (
                token TEXT PRIMARY KEY,
                user_id TEXT NOT NULL,
                created_at TEXT NOT NULL,
                expires_at TEXT NOT NULL,
                FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
            );

            CREATE TABLE IF NOT EXISTS dark_sky_sites (
                id TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                region TEXT NOT NULL,
                latitude REAL NOT NULL,
                longitude REAL NOT NULL,
                bortle_class INTEGER NOT NULL,
                elevation_meters INTEGER NOT NULL,
                description TEXT NOT NULL,
                added_by_user_id TEXT,
                added_by_handle TEXT NOT NULL,
                created_at TEXT NOT NULL,
                FOREIGN KEY (added_by_user_id) REFERENCES users(id) ON DELETE SET NULL
            );

            CREATE TABLE IF NOT EXISTS sky_reports (
                id TEXT PRIMARY KEY,
                site_id TEXT NOT NULL,
                user_id TEXT NOT NULL,
                author_handle TEXT NOT NULL,
                observed_bortle INTEGER NOT NULL,
                transparency_rating INTEGER NOT NULL,
                seeing_rating INTEGER NOT NULL,
                notes TEXT NOT NULL,
                created_at TEXT NOT NULL,
                FOREIGN KEY (site_id) REFERENCES dark_sky_sites(id) ON DELETE CASCADE,
                FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
            );

            CREATE TABLE IF NOT EXISTS expeditions (
                id TEXT PRIMARY KEY,
                user_id TEXT NOT NULL,
                client_id TEXT NOT NULL,
                title TEXT NOT NULL,
                site_id TEXT,
                planned_date TEXT NOT NULL,
                gear_summary TEXT NOT NULL,
                notes TEXT NOT NULL,
                updated_at INTEGER NOT NULL,
                UNIQUE(user_id, client_id),
                FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
                FOREIGN KEY (site_id) REFERENCES dark_sky_sites(id) ON DELETE SET NULL
            );

            CREATE TABLE IF NOT EXISTS target_observations (
                id TEXT PRIMARY KEY,
                expedition_id TEXT NOT NULL,
                client_id TEXT NOT NULL,
                object_name TEXT NOT NULL,
                catalog_code TEXT NOT NULL,
                focal_length_mm INTEGER NOT NULL,
                iso INTEGER NOT NULL,
                shutter_seconds REAL NOT NULL,
                frame_count INTEGER NOT NULL,
                captured INTEGER NOT NULL DEFAULT 0,
                field_notes TEXT NOT NULL,
                created_at INTEGER NOT NULL,
                FOREIGN KEY (expedition_id) REFERENCES expeditions(id) ON DELETE CASCADE
            );
            """
        )
        now = utc_now_iso()
        for site in SEED_SITES:
            conn.execute(
                """
                INSERT OR IGNORE INTO dark_sky_sites (
                    id, name, region, latitude, longitude, bortle_class,
                    elevation_meters, description, added_by_user_id, added_by_handle, created_at
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, NULL, ?, ?)
                """,
                (*site, "DarkSky Registry", now),
            )
    conn.close()


def hash_password(password, salt_hex=None):
    if salt_hex is None:
        salt_bytes = secrets.token_bytes(16)
        salt_hex = salt_bytes.hex()
    else:
        salt_bytes = bytes.fromhex(salt_hex)
    derived = hashlib.pbkdf2_hmac("sha256", password.encode("utf-8"), salt_bytes, 120000)
    return derived.hex(), salt_hex


def verify_password(password, stored_hash, stored_salt):
    computed, _ = hash_password(password, stored_salt)
    return hmac.compare_digest(computed, stored_hash)


def build_user_profile(conn, user_row):
    uid = user_row["id"]
    exp_count = conn.execute(
        "SELECT COUNT(*) AS c FROM expeditions WHERE user_id = ?", (uid,)
    ).fetchone()["c"]
    obs_count = conn.execute(
        """
        SELECT COUNT(*) AS c FROM target_observations t
        JOIN expeditions e ON e.id = t.expedition_id
        WHERE e.user_id = ?
        """,
        (uid,),
    ).fetchone()["c"]
    sites_count = conn.execute(
        "SELECT COUNT(*) AS c FROM dark_sky_sites WHERE added_by_user_id = ?", (uid,)
    ).fetchone()["c"]
    reports_count = conn.execute(
        "SELECT COUNT(*) AS c FROM sky_reports WHERE user_id = ?", (uid,)
    ).fetchone()["c"]
    return {
        "id": user_row["id"],
        "email": user_row["email"],
        "displayName": user_row["display_name"],
        "observatoryHandle": user_row["observatory_handle"],
        "homeBortle": user_row["home_bortle"],
        "primaryOptics": user_row["primary_optics"],
        "bio": user_row["bio"],
        "joinedAt": user_row["created_at"],
        "expeditionCount": exp_count,
        "observationCount": obs_count,
        "contributedSitesCount": sites_count,
        "reportsCount": reports_count,
    }


def serialize_site(row):
    return {
        "id": row["id"],
        "name": row["name"],
        "region": row["region"],
        "latitude": row["latitude"],
        "longitude": row["longitude"],
        "bortleClass": row["bortle_class"],
        "elevationMeters": row["elevation_meters"],
        "description": row["description"],
        "addedByHandle": row["added_by_handle"],
        "createdAt": row["created_at"],
        "reportCount": row["report_count"],
    }


def serialize_report(row):
    return {
        "id": row["id"],
        "siteId": row["site_id"],
        "authorHandle": row["author_handle"],
        "observedBortle": row["observed_bortle"],
        "transparencyRating": row["transparency_rating"],
        "seeingRating": row["seeing_rating"],
        "notes": row["notes"],
        "createdAt": row["created_at"],
    }


def serialize_expedition(conn, exp_row):
    obs_rows = conn.execute(
        """
        SELECT * FROM target_observations
        WHERE expedition_id = ?
        ORDER BY created_at ASC
        """,
        (exp_row["id"],),
    ).fetchall()
    return {
        "id": exp_row["id"],
        "clientId": exp_row["client_id"],
        "title": exp_row["title"],
        "siteId": exp_row["site_id"],
        "plannedDate": exp_row["planned_date"],
        "gearSummary": exp_row["gear_summary"],
        "notes": exp_row["notes"],
        "updatedAt": exp_row["updated_at"],
        "observations": [
            {
                "id": o["id"],
                "clientId": o["client_id"],
                "objectName": o["object_name"],
                "catalogCode": o["catalog_code"],
                "focalLengthMm": o["focal_length_mm"],
                "iso": o["iso"],
                "shutterSeconds": o["shutter_seconds"],
                "frameCount": o["frame_count"],
                "captured": bool(o["captured"]),
                "fieldNotes": o["field_notes"],
                "createdAt": o["created_at"],
            }
            for o in obs_rows
        ],
    }


class NoctilucaHandler(BaseHTTPRequestHandler):
    def log_message(self, format, *args):
        print(f"[{utc_now_iso()}] {self.address_string()} {format % args}")

    def send_json(self, status_code, payload):
        body = json.dumps(payload).encode("utf-8")
        self.send_response(status_code)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def read_json_body(self):
        length = int(self.headers.get("Content-Length", "0"))
        if length <= 0:
            return {}
        raw = self.rfile.read(length)
        return json.loads(raw.decode("utf-8"))

    def extract_bearer_token(self):
        auth = self.headers.get("Authorization", "")
        if auth.startswith("Bearer "):
            return auth[7:].strip()
        return None

    def require_auth(self, conn):
        token = self.extract_bearer_token()
        if not token:
            self.send_json(401, {"error": "Authentication required"})
            return None, None
        row = conn.execute(
            """
            SELECT s.token, s.expires_at, u.*
            FROM sessions s
            JOIN users u ON u.id = s.user_id
            WHERE s.token = ?
            """,
            (token,),
        ).fetchone()
        if row is None:
            self.send_json(401, {"error": "Invalid or expired session token"})
            return None, None
        if row["expires_at"] < utc_now_iso():
            conn.execute("DELETE FROM sessions WHERE token = ?", (token,))
            conn.commit()
            self.send_json(401, {"error": "Session expired, please sign in again"})
            return None, None
        return token, row

    def do_GET(self):
        parsed = urlparse(self.path)
        path = parsed.path.rstrip("/") or "/"
        conn = get_connection()
        try:
            if path == "/api/health":
                self.send_json(200, {"status": "ok", "timestamp": utc_now_iso()})
                return

            if path == "/api/auth/me":
                _, user = self.require_auth(conn)
                if user is None:
                    return
                self.send_json(200, build_user_profile(conn, user))
                return

            if path == "/api/sites":
                rows = conn.execute(
                    """
                    SELECT s.*, COUNT(r.id) AS report_count
                    FROM dark_sky_sites s
                    LEFT JOIN sky_reports r ON r.site_id = s.id
                    GROUP BY s.id
                    ORDER BY s.bortle_class ASC, s.name ASC
                    """
                ).fetchall()
                self.send_json(200, {"sites": [serialize_site(r) for r in rows]})
                return

            match_reports = re.match(r"^/api/sites/([^/]+)/reports$", path)
            if match_reports:
                site_id = match_reports.group(1)
                site = conn.execute(
                    "SELECT id FROM dark_sky_sites WHERE id = ?", (site_id,)
                ).fetchone()
                if site is None:
                    self.send_json(404, {"error": "Dark-sky site not found"})
                    return
                rows = conn.execute(
                    """
                    SELECT * FROM sky_reports
                    WHERE site_id = ?
                    ORDER BY created_at DESC
                    """,
                    (site_id,),
                ).fetchall()
                self.send_json(200, {"reports": [serialize_report(r) for r in rows]})
                return

            if path == "/api/expeditions":
                _, user = self.require_auth(conn)
                if user is None:
                    return
                rows = conn.execute(
                    """
                    SELECT * FROM expeditions
                    WHERE user_id = ?
                    ORDER BY updated_at DESC
                    """,
                    (user["id"],),
                ).fetchall()
                self.send_json(
                    200, {"expeditions": [serialize_expedition(conn, r) for r in rows]}
                )
                return

            self.send_json(404, {"error": "Endpoint not found"})
        except Exception as exc:
            self.send_json(500, {"error": f"Server error: {exc}"})
        finally:
            conn.close()

    def do_POST(self):
        parsed = urlparse(self.path)
        path = parsed.path.rstrip("/") or "/"
        conn = get_connection()
        try:
            body = self.read_json_body()
        except Exception:
            conn.close()
            self.send_json(400, {"error": "Invalid JSON payload"})
            return

        try:
            if path == "/api/auth/register":
                email = str(body.get("email", "")).strip().lower()
                password = str(body.get("password", ""))
                display_name = str(body.get("displayName", "")).strip()
                handle = str(body.get("observatoryHandle", "")).strip().lstrip("@")
                home_bortle = int(body.get("homeBortle", 5))
                primary_optics = str(body.get("primaryOptics", "")).strip()

                if not EMAIL_REGEX.match(email):
                    self.send_json(400, {"error": "Enter a valid email address"})
                    return
                if len(password) < 6:
                    self.send_json(400, {"error": "Password must be at least 6 characters"})
                    return
                if len(display_name) < 2:
                    self.send_json(400, {"error": "Display name must be at least 2 characters"})
                    return
                if not HANDLE_REGEX.match(handle):
                    self.send_json(
                        400,
                        {"error": "Handle must be 3-24 characters (letters, digits, _, ., -)"},
                    )
                    return
                if home_bortle < 1 or home_bortle > 9:
                    self.send_json(400, {"error": "Home Bortle class must be between 1 and 9"})
                    return

                existing_email = conn.execute(
                    "SELECT id FROM users WHERE email = ?", (email,)
                ).fetchone()
                if existing_email:
                    self.send_json(409, {"error": "An account with this email already exists"})
                    return
                existing_handle = conn.execute(
                    "SELECT id FROM users WHERE LOWER(observatory_handle) = LOWER(?)",
                    (handle,),
                ).fetchone()
                if existing_handle:
                    self.send_json(409, {"error": "This observatory handle is already taken"})
                    return

                user_id = f"usr-{uuid.uuid4().hex[:12]}"
                pwd_hash, pwd_salt = hash_password(password)
                now = utc_now_iso()
                token = secrets.token_urlsafe(32)
                expires = (datetime.now(timezone.utc) + timedelta(days=30)).strftime(
                    "%Y-%m-%dT%H:%M:%SZ"
                )

                with conn:
                    conn.execute(
                        """
                        INSERT INTO users (
                            id, email, password_hash, password_salt, display_name,
                            observatory_handle, home_bortle, primary_optics, bio, created_at
                        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, '', ?)
                        """,
                        (
                            user_id,
                            email,
                            pwd_hash,
                            pwd_salt,
                            display_name,
                            handle,
                            home_bortle,
                            primary_optics,
                            now,
                        ),
                    )
                    conn.execute(
                        """
                        INSERT INTO sessions (token, user_id, created_at, expires_at)
                        VALUES (?, ?, ?, ?)
                        """,
                        (token, user_id, now, expires),
                    )

                user_row = conn.execute(
                    "SELECT * FROM users WHERE id = ?", (user_id,)
                ).fetchone()
                self.send_json(
                    201, {"token": token, "user": build_user_profile(conn, user_row)}
                )
                return

            if path == "/api/auth/login":
                email = str(body.get("email", "")).strip().lower()
                password = str(body.get("password", ""))
                user_row = conn.execute(
                    "SELECT * FROM users WHERE email = ?", (email,)
                ).fetchone()
                if user_row is None or not verify_password(
                    password, user_row["password_hash"], user_row["password_salt"]
                ):
                    self.send_json(401, {"error": "Invalid email or password"})
                    return

                token = secrets.token_urlsafe(32)
                now = utc_now_iso()
                expires = (datetime.now(timezone.utc) + timedelta(days=30)).strftime(
                    "%Y-%m-%dT%H:%M:%SZ"
                )
                with conn:
                    conn.execute(
                        """
                        INSERT INTO sessions (token, user_id, created_at, expires_at)
                        VALUES (?, ?, ?, ?)
                        """,
                        (token, user_row["id"], now, expires),
                    )
                self.send_json(
                    200, {"token": token, "user": build_user_profile(conn, user_row)}
                )
                return

            if path == "/api/auth/logout":
                token = self.extract_bearer_token()
                if token:
                    with conn:
                        conn.execute("DELETE FROM sessions WHERE token = ?", (token,))
                self.send_json(200, {"loggedOut": True})
                return

            if path == "/api/sites":
                _, user = self.require_auth(conn)
                if user is None:
                    return
                name = str(body.get("name", "")).strip()
                region = str(body.get("region", "")).strip()
                description = str(body.get("description", "")).strip()
                try:
                    latitude = float(body.get("latitude"))
                    longitude = float(body.get("longitude"))
                    bortle = int(body.get("bortleClass"))
                    elevation = int(body.get("elevationMeters", 0))
                except (TypeError, ValueError):
                    self.send_json(400, {"error": "Invalid numeric coordinates or Bortle value"})
                    return

                if len(name) < 3 or len(region) < 2:
                    self.send_json(400, {"error": "Name and region are required"})
                    return
                if not (-90.0 <= latitude <= 90.0 and -180.0 <= longitude <= 180.0):
                    self.send_json(400, {"error": "Coordinates are out of valid range"})
                    return
                if not (1 <= bortle <= 9):
                    self.send_json(400, {"error": "Bortle class must be between 1 and 9"})
                    return

                site_id = f"site-{uuid.uuid4().hex[:10]}"
                now = utc_now_iso()
                with conn:
                    conn.execute(
                        """
                        INSERT INTO dark_sky_sites (
                            id, name, region, latitude, longitude, bortle_class,
                            elevation_meters, description, added_by_user_id,
                            added_by_handle, created_at
                        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """,
                        (
                            site_id,
                            name,
                            region,
                            latitude,
                            longitude,
                            bortle,
                            elevation,
                            description or "Community submitted dark-sky observing site.",
                            user["id"],
                            user["observatory_handle"],
                            now,
                        ),
                    )
                row = conn.execute(
                    """
                    SELECT s.*, 0 AS report_count
                    FROM dark_sky_sites s
                    WHERE s.id = ?
                    """,
                    (site_id,),
                ).fetchone()
                self.send_json(201, serialize_site(row))
                return

            match_reports = re.match(r"^/api/sites/([^/]+)/reports$", path)
            if match_reports:
                _, user = self.require_auth(conn)
                if user is None:
                    return
                site_id = match_reports.group(1)
                site = conn.execute(
                    "SELECT id FROM dark_sky_sites WHERE id = ?", (site_id,)
                ).fetchone()
                if site is None:
                    self.send_json(404, {"error": "Dark-sky site not found"})
                    return
                try:
                    observed_bortle = int(body.get("observedBortle"))
                    transparency = int(body.get("transparencyRating"))
                    seeing = int(body.get("seeingRating"))
                except (TypeError, ValueError):
                    self.send_json(400, {"error": "Invalid sky rating values"})
                    return
                notes = str(body.get("notes", "")).strip()
                if not (1 <= observed_bortle <= 9):
                    self.send_json(400, {"error": "Observed Bortle must be between 1 and 9"})
                    return
                if not (1 <= transparency <= 5 and 1 <= seeing <= 5):
                    self.send_json(400, {"error": "Transparency and seeing must be between 1 and 5"})
                    return
                if len(notes) < 3:
                    self.send_json(400, {"error": "Please include brief sky condition notes"})
                    return

                report_id = f"rep-{uuid.uuid4().hex[:10]}"
                now = utc_now_iso()
                with conn:
                    conn.execute(
                        """
                        INSERT INTO sky_reports (
                            id, site_id, user_id, author_handle, observed_bortle,
                            transparency_rating, seeing_rating, notes, created_at
                        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """,
                        (
                            report_id,
                            site_id,
                            user["id"],
                            user["observatory_handle"],
                            observed_bortle,
                            transparency,
                            seeing,
                            notes,
                            now,
                        ),
                    )
                row = conn.execute(
                    "SELECT * FROM sky_reports WHERE id = ?", (report_id,)
                ).fetchone()
                self.send_json(201, serialize_report(row))
                return

            if path == "/api/expeditions":
                _, user = self.require_auth(conn)
                if user is None:
                    return
                client_id = str(body.get("clientId", "")).strip()
                title = str(body.get("title", "")).strip()
                site_id = body.get("siteId")
                if site_id is not None:
                    site_id = str(site_id).strip() or None
                    if site_id:
                        exists = conn.execute(
                            "SELECT id FROM dark_sky_sites WHERE id = ?", (site_id,)
                        ).fetchone()
                        if exists is None:
                            site_id = None
                planned_date = str(body.get("plannedDate", "")).strip()
                gear_summary = str(body.get("gearSummary", "")).strip()
                notes = str(body.get("notes", "")).strip()
                updated_at = int(body.get("updatedAt", int(datetime.now(timezone.utc).timestamp() * 1000)))
                observations = body.get("observations", [])

                if not client_id or len(title) < 2:
                    self.send_json(400, {"error": "Expedition clientId and title are required"})
                    return

                existing = conn.execute(
                    "SELECT id FROM expeditions WHERE user_id = ? AND client_id = ?",
                    (user["id"], client_id),
                ).fetchone()
                exp_id = existing["id"] if existing else f"exp-{uuid.uuid4().hex[:12]}"

                with conn:
                    if existing:
                        conn.execute(
                            """
                            UPDATE expeditions
                            SET title = ?, site_id = ?, planned_date = ?,
                                gear_summary = ?, notes = ?, updated_at = ?
                            WHERE id = ?
                            """,
                            (
                                title,
                                site_id,
                                planned_date,
                                gear_summary,
                                notes,
                                updated_at,
                                exp_id,
                            ),
                        )
                        conn.execute(
                            "DELETE FROM target_observations WHERE expedition_id = ?",
                            (exp_id,),
                        )
                    else:
                        conn.execute(
                            """
                            INSERT INTO expeditions (
                                id, user_id, client_id, title, site_id,
                                planned_date, gear_summary, notes, updated_at
                            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                            """,
                            (
                                exp_id,
                                user["id"],
                                client_id,
                                title,
                                site_id,
                                planned_date,
                                gear_summary,
                                notes,
                                updated_at,
                            ),
                        )

                    for obs in observations:
                        obs_id = f"obs-{uuid.uuid4().hex[:12]}"
                        conn.execute(
                            """
                            INSERT INTO target_observations (
                                id, expedition_id, client_id, object_name, catalog_code,
                                focal_length_mm, iso, shutter_seconds, frame_count,
                                captured, field_notes, created_at
                            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                            """,
                            (
                                obs_id,
                                exp_id,
                                str(obs.get("clientId", obs_id)),
                                str(obs.get("objectName", "")).strip(),
                                str(obs.get("catalogCode", "")).strip(),
                                int(obs.get("focalLengthMm", 50)),
                                int(obs.get("iso", 1600)),
                                float(obs.get("shutterSeconds", 15.0)),
                                int(obs.get("frameCount", 20)),
                                1 if obs.get("captured") else 0,
                                str(obs.get("fieldNotes", "")).strip(),
                                int(obs.get("createdAt", updated_at)),
                            ),
                        )

                exp_row = conn.execute(
                    "SELECT * FROM expeditions WHERE id = ?", (exp_id,)
                ).fetchone()
                self.send_json(200, serialize_expedition(conn, exp_row))
                return

            self.send_json(404, {"error": "Endpoint not found"})
        except Exception as exc:
            self.send_json(500, {"error": f"Server error: {exc}"})
        finally:
            conn.close()

    def do_PATCH(self):
        parsed = urlparse(self.path)
        path = parsed.path.rstrip("/") or "/"
        conn = get_connection()
        try:
            body = self.read_json_body()
        except Exception:
            conn.close()
            self.send_json(400, {"error": "Invalid JSON payload"})
            return

        try:
            if path == "/api/profile":
                _, user = self.require_auth(conn)
                if user is None:
                    return
                display_name = str(body.get("displayName", user["display_name"])).strip()
                handle = str(
                    body.get("observatoryHandle", user["observatory_handle"])
                ).strip().lstrip("@")
                home_bortle = int(body.get("homeBortle", user["home_bortle"]))
                primary_optics = str(body.get("primaryOptics", user["primary_optics"])).strip()
                bio = str(body.get("bio", user["bio"])).strip()

                if len(display_name) < 2:
                    self.send_json(400, {"error": "Display name must be at least 2 characters"})
                    return
                if not HANDLE_REGEX.match(handle):
                    self.send_json(
                        400,
                        {"error": "Handle must be 3-24 characters (letters, digits, _, ., -)"},
                    )
                    return
                if not (1 <= home_bortle <= 9):
                    self.send_json(400, {"error": "Home Bortle class must be between 1 and 9"})
                    return

                conflict = conn.execute(
                    "SELECT id FROM users WHERE LOWER(observatory_handle) = LOWER(?) AND id != ?",
                    (handle, user["id"]),
                ).fetchone()
                if conflict:
                    self.send_json(409, {"error": "This observatory handle is already taken"})
                    return

                with conn:
                    conn.execute(
                        """
                        UPDATE users
                        SET display_name = ?, observatory_handle = ?, home_bortle = ?,
                            primary_optics = ?, bio = ?
                        WHERE id = ?
                        """,
                        (
                            display_name,
                            handle,
                            home_bortle,
                            primary_optics,
                            bio,
                            user["id"],
                        ),
                    )
                updated = conn.execute(
                    "SELECT * FROM users WHERE id = ?", (user["id"],)
                ).fetchone()
                self.send_json(200, build_user_profile(conn, updated))
                return

            self.send_json(404, {"error": "Endpoint not found"})
        except Exception as exc:
            self.send_json(500, {"error": f"Server error: {exc}"})
        finally:
            conn.close()

    def do_DELETE(self):
        parsed = urlparse(self.path)
        path = parsed.path.rstrip("/") or "/"
        conn = get_connection()
        try:
            match_exp = re.match(r"^/api/expeditions/([^/]+)$", path)
            if match_exp:
                _, user = self.require_auth(conn)
                if user is None:
                    return
                exp_id = match_exp.group(1)
                with conn:
                    conn.execute(
                        "DELETE FROM expeditions WHERE id = ? AND user_id = ?",
                        (exp_id, user["id"]),
                    )
                self.send_json(200, {"deleted": True})
                return

            self.send_json(404, {"error": "Endpoint not found"})
        except Exception as exc:
            self.send_json(500, {"error": f"Server error: {exc}"})
        finally:
            conn.close()


def main():
    init_db()
    server = ThreadingHTTPServer((HOST, PORT), NoctilucaHandler)
    print(f"Noctiluca API listening on http://{HOST}:{PORT}")
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        pass
    finally:
        server.server_close()


if __name__ == "__main__":
    main()
