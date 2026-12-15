package com.noctiluca.app.data.mapper

import com.noctiluca.app.data.local.entity.DarkSkySiteEntity
import com.noctiluca.app.data.local.entity.ExpeditionEntity
import com.noctiluca.app.data.local.entity.ExpeditionWithDetails
import com.noctiluca.app.data.local.entity.HourlyForecastEntity
import com.noctiluca.app.data.local.entity.KpReadingEntity
import com.noctiluca.app.data.local.entity.SkyReportEntity
import com.noctiluca.app.data.local.entity.SpaceAlertEntity
import com.noctiluca.app.data.local.entity.TargetObservationEntity
import com.noctiluca.app.data.remote.dto.DarkSkySiteDto
import com.noctiluca.app.data.remote.dto.ExpeditionSyncDto
import com.noctiluca.app.data.remote.dto.NoaaAlertDto
import com.noctiluca.app.data.remote.dto.NoaaKpReadingDto
import com.noctiluca.app.data.remote.dto.SkyReportDto
import com.noctiluca.app.data.remote.dto.TargetObservationSyncDto
import com.noctiluca.app.data.remote.dto.UserProfileDto
import com.noctiluca.app.domain.model.AlertSeverity
import com.noctiluca.app.domain.model.DarkSkySite
import com.noctiluca.app.domain.model.Expedition
import com.noctiluca.app.domain.model.HourlySkySlot
import com.noctiluca.app.domain.model.KpReading
import com.noctiluca.app.domain.model.SkyReport
import com.noctiluca.app.domain.model.SpaceAlert
import com.noctiluca.app.domain.model.SyncState
import com.noctiluca.app.domain.model.TargetObservation
import com.noctiluca.app.domain.model.UserProfile

fun NoaaKpReadingDto.toEntity(fetchedAt: Long): KpReadingEntity {
    return KpReadingEntity(
        timeTag = timeTag,
        kpValue = kp,
        aRunning = aRunning,
        stationCount = stationCount,
        fetchedAt = fetchedAt
    )
}

fun KpReadingEntity.toDomain(): KpReading {
    return KpReading(
        timeTag = timeTag,
        kpValue = kpValue,
        aRunning = aRunning,
        stationCount = stationCount,
        fetchedAt = fetchedAt
    )
}

fun NoaaAlertDto.toEntity(fetchedAt: Long): SpaceAlertEntity {
    val lines = message
        .replace("\r", "")
        .split("\n")
        .map { it.trim() }
        .filter { it.isNotEmpty() }

    val headline = lines.firstOrNull { line ->
        line.startsWith("WARNING:", ignoreCase = true) ||
            line.startsWith("ALERT:", ignoreCase = true) ||
            line.startsWith("WATCH:", ignoreCase = true) ||
            line.startsWith("SUMMARY:", ignoreCase = true)
    } ?: lines.firstOrNull() ?: productId

    val details = lines
        .filterNot {
            it.startsWith("Space Weather Message Code", ignoreCase = true) ||
                it.startsWith("Serial Number", ignoreCase = true) ||
                it.startsWith("NOAA Space Weather Scale", ignoreCase = true) ||
                it.startsWith("www.swpc", ignoreCase = true) ||
                it == headline
        }
        .take(3)
        .joinToString(" · ")
        .ifBlank { headline }

    val upper = message.uppercase()
    val severity = when {
        upper.contains("EXTENDED WARNING") || upper.contains("GEOMAGNETIC K-INDEX OF 5") ||
            upper.contains("G2") || upper.contains("G3") || upper.contains("G4") ||
            upper.contains("G5") || upper.contains("ALERT:") -> AlertSeverity.STORM
        upper.contains("WARNING:") -> AlertSeverity.WARNING
        upper.contains("WATCH:") -> AlertSeverity.WATCH
        else -> AlertSeverity.INFO
    }

    return SpaceAlertEntity(
        id = "${productId}_${issueDatetime}".replace(" ", "_"),
        productId = productId,
        issuedAt = issueDatetime.take(16),
        title = headline.take(110),
        summary = details.take(260),
        severity = severity.name,
        fetchedAt = fetchedAt
    )
}

fun SpaceAlertEntity.toDomain(): SpaceAlert {
    val parsedSeverity = runCatching { AlertSeverity.valueOf(severity) }
        .getOrDefault(AlertSeverity.INFO)
    return SpaceAlert(
        id = id,
        productId = productId,
        issuedAt = issuedAt,
        title = title,
        summary = summary,
        severity = parsedSeverity,
        fetchedAt = fetchedAt
    )
}

fun UserProfileDto.toDomain(): UserProfile {
    return UserProfile(
        id = id,
        email = email,
        displayName = displayName,
        observatoryHandle = observatoryHandle,
        homeBortle = homeBortle,
        primaryOptics = primaryOptics,
        bio = bio,
        joinedAt = joinedAt,
        expeditionCount = expeditionCount,
        observationCount = observationCount,
        contributedSitesCount = contributedSitesCount,
        reportsCount = reportsCount
    )
}

fun DarkSkySiteDto.toEntity(existing: DarkSkySiteEntity?): DarkSkySiteEntity {
    return DarkSkySiteEntity(
        id = id,
        name = name,
        region = region,
        latitude = latitude,
        longitude = longitude,
        bortleClass = bortleClass,
        elevationMeters = elevationMeters,
        description = description,
        addedByHandle = addedByHandle,
        createdAt = createdAt,
        reportCount = reportCount,
        isFavorite = existing?.isFavorite ?: false,
        lastCloudCover = existing?.lastCloudCover,
        lastVisibilityKm = existing?.lastVisibilityKm,
        lastTempC = existing?.lastTempC,
        lastWindKmh = existing?.lastWindKmh,
        lastSunset = existing?.lastSunset,
        lastSunrise = existing?.lastSunrise,
        lastForecastFetchedAt = existing?.lastForecastFetchedAt
    )
}

fun DarkSkySiteEntity.toDomain(): DarkSkySite {
    return DarkSkySite(
        id = id,
        name = name,
        region = region,
        latitude = latitude,
        longitude = longitude,
        bortleClass = bortleClass,
        elevationMeters = elevationMeters,
        description = description,
        addedByHandle = addedByHandle,
        createdAt = createdAt,
        reportCount = reportCount,
        isFavorite = isFavorite,
        lastCloudCover = lastCloudCover,
        lastVisibilityKm = lastVisibilityKm,
        lastTempC = lastTempC,
        lastWindKmh = lastWindKmh,
        lastSunset = lastSunset,
        lastForecastFetchedAt = lastForecastFetchedAt
    )
}

fun HourlyForecastEntity.toDomain(): HourlySkySlot {
    return HourlySkySlot(
        timeLabel = timeLabel,
        cloudCoverPercent = cloudCoverPercent,
        temperatureC = temperatureC,
        visibilityKm = visibilityKm
    )
}

fun SkyReportDto.toEntity(): SkyReportEntity {
    return SkyReportEntity(
        id = id,
        siteId = siteId,
        authorHandle = authorHandle,
        observedBortle = observedBortle,
        transparencyRating = transparencyRating,
        seeingRating = seeingRating,
        notes = notes,
        createdAt = createdAt
    )
}

fun SkyReportEntity.toDomain(): SkyReport {
    return SkyReport(
        id = id,
        siteId = siteId,
        authorHandle = authorHandle,
        observedBortle = observedBortle,
        transparencyRating = transparencyRating,
        seeingRating = seeingRating,
        notes = notes,
        createdAt = createdAt
    )
}

fun TargetObservationEntity.toDomain(): TargetObservation {
    return TargetObservation(
        id = id,
        expeditionId = expeditionId,
        objectName = objectName,
        catalogCode = catalogCode,
        focalLengthMm = focalLengthMm,
        iso = iso,
        shutterSeconds = shutterSeconds,
        frameCount = frameCount,
        captured = captured,
        fieldNotes = fieldNotes,
        createdAt = createdAt
    )
}

fun ExpeditionWithDetails.toDomain(): Expedition {
    val parsedSync = runCatching { SyncState.valueOf(expedition.syncState) }
        .getOrDefault(SyncState.LOCAL_ONLY)
    return Expedition(
        id = expedition.id,
        remoteId = expedition.remoteId,
        title = expedition.title,
        siteId = expedition.siteId,
        siteName = site?.name,
        plannedDate = expedition.plannedDate,
        gearSummary = expedition.gearSummary,
        notes = expedition.notes,
        bortleEstimate = expedition.bortleEstimate,
        syncState = parsedSync,
        updatedAt = expedition.updatedAt,
        observations = observations
            .sortedBy { it.createdAt }
            .map { it.toDomain() }
    )
}

fun TargetObservationEntity.toSyncDto(): TargetObservationSyncDto {
    return TargetObservationSyncDto(
        id = id,
        clientId = id,
        objectName = objectName,
        catalogCode = catalogCode,
        focalLengthMm = focalLengthMm,
        iso = iso,
        shutterSeconds = shutterSeconds,
        frameCount = frameCount,
        captured = captured,
        fieldNotes = fieldNotes,
        createdAt = createdAt
    )
}

fun ExpeditionSyncDto.toEntity(ownerUserId: String): Pair<ExpeditionEntity, List<TargetObservationEntity>> {
    val localId = clientId.ifBlank { id }
    val expEntity = ExpeditionEntity(
        id = localId,
        remoteId = id,
        ownerUserId = ownerUserId,
        title = title,
        siteId = siteId,
        plannedDate = plannedDate,
        gearSummary = gearSummary,
        notes = notes,
        bortleEstimate = 4,
        syncState = SyncState.SYNCED.name,
        updatedAt = updatedAt
    )
    val obsEntities = observations.map { dto ->
        TargetObservationEntity(
            id = dto.clientId.ifBlank { dto.id },
            expeditionId = localId,
            objectName = dto.objectName,
            catalogCode = dto.catalogCode,
            focalLengthMm = dto.focalLengthMm,
            iso = dto.iso,
            shutterSeconds = dto.shutterSeconds,
            frameCount = dto.frameCount,
            captured = dto.captured,
            fieldNotes = dto.fieldNotes,
            createdAt = dto.createdAt
        )
    }
    return expEntity to obsEntities
}
