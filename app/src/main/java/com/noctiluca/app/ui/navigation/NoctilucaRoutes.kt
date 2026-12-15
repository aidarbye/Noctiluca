package com.noctiluca.app.ui.navigation

object NoctilucaRoutes {
    const val SKY = "sky"
    const val SITES = "sites"
    const val SITE_DETAIL = "site_detail/{siteId}"
    const val FIELD_LOG = "field_log"
    const val EXPEDITION_DETAIL = "expedition_detail/{expeditionId}"
    const val PROFILE = "profile"
    const val AUTH = "auth"

    fun siteDetail(siteId: String): String = "site_detail/$siteId"
    fun expeditionDetail(expeditionId: String): String = "expedition_detail/$expeditionId"
}
