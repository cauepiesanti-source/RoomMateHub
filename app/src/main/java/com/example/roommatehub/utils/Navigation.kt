package com.example.roommatehub.utils

import android.net.Uri

object Screens {

    const val ENTRY_SCREEN = "EntryScreen"
    const val LOGIN_SCREEN = "LoginScreen"
    const val RECOVERY_PASSWORD_REQUEST_SCREEN = "RecoveryPasswordRequestScreen"
    const val CHOOSE_ACCOUNT_TYPE_SCREEN = "ChooseAccountTypeScreen"
    const val OWNER_FILL_PERSONAL_DATA_SCREEN = "OwnerFillPersonalDataScreen"
    const val OWNER_EDIT_PERSONAL_DATA_SCREEN = "OwnerEditPersonalDataScreen"
    const val OWNER_MAIN_SCREEN = "OwnerMainScreen"
    const val TENANT_FILL_PERSONAL_DATA_SCREEN = "TenantFillPersonalDataScreen"

    const val TENANT_MAIN_SCREEN = "TenantMainScreen"
    const val TENANT_EDIT_PERSONAL_DATA_SCREEN = "TenantEditPersonalDataScreen"

    const val OWNER_CREATE_LISTING_SCREEN = "OwnerCreateListingScreen"

    const val OWNER_EDIT_LISTING_SCREEN =
        "OwnerEditListingScreen/{listingId}"

    fun ownerEditListingRoute(listingId: String): String =
        "OwnerEditListingScreen/${Uri.encode(listingId)}"

}
