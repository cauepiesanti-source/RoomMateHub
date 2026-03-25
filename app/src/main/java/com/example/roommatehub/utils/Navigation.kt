package com.example.roommatehub.utils

object Screens {

    const val ENTRY_SCREEN = "EntryScreen"
    const val LOGIN_SCREEN = "LoginScreen"
    const val RECOVERY_PASSWORD_REQUEST_SCREEN = "RecoveryPasswordRequestScreen"
    const val RECOVERY_PASSWORD_RECEIVE_CODE_SCREEN = "RecoveryPasswordReceiveCodeScreen"
    const val RECOVERY_PASSWORD_NEW_PASSWORD_SCREEN = "RecoveryPasswordNewPasswordScreen"
    const val CHOOSE_ACCOUNT_TYPE_SCREEN = "ChooseAccountTypeScreen"
    const val OWNER_FILL_PERSONAL_DATA_SCREEN = "OwnerFillPersonalDataScreen"
    const val OWNER_EDIT_PERSONAL_DATA_SCREEN = "OwnerEditPersonalDataScreen"
    const val OWNER_FILL_PROPERTY_DATA_SCREEN = "OwnerFillPropertyDataScreen"
    const val OWNER_PRE_VIEW_LISTING_SCREEN = "OwnerPreViewListingScreen"
    const val OWNER_CREATE_ACCOUNT_SCREEN = "OwnerCreateAccountScreen"
    const val OWNER_MAIN_SCREEN = "OwnerMainScreen"
    const val TENANT_FILL_PERSONAL_DATA_SCREEN = "TenantFillPersonalDataScreen"
    const val TENANT_CREATE_ACCOUNT_SCREEN = "TenantCreateAccountScreen"
    const val TENANT_MAIN_SCREEN = "TenantMainScreen"
    const val TENANT_EDIT_PERSONAL_DATA_SCREEN = "TenantEditPersonalDataScreen"

//    const val TENANT_REQUESTS_SCREEN = "TenantRequestsScreen"

    const val OWNER_CREATE_LISTING_SCREEN = "OwnerCreateListingScreen"

    const val OWNER_EDIT_LISTING_SCREEN = "OwnerEditListingScreen"

//    const val OWNER_CONFIRMATION_SCREEN = "OwnerConfirmationScreen"

    const val GET_CEP_SCREEN = "GetCepScreen"

}

object Routes {

    enum class UserType { OWNER,TENANT;}
    enum class ScreenMode { CREATE,EDIT;}
    enum class ScreenFeature { PROFILE,AD;}
    sealed class Screens (val route: String) {

        sealed class Owner (route: String) : Screens(route) {

            object CreateProfile: Owner("owner_profile/create") {
                val user_type = UserType.OWNER
                val screen_mode = ScreenMode.CREATE
                val screen_feature = ScreenFeature.PROFILE
            }

            object EditProfile: Owner("owner_profile/edit") {
                val user_type = UserType.OWNER
                val screen_mode = ScreenMode.EDIT
                val screen_feature = ScreenFeature.PROFILE
            }

            object CreateAd: Owner("owner_ad/create") {
                val user_type = UserType.OWNER
                val screen_mode = ScreenMode.CREATE
                val screen_feature = ScreenFeature.AD

            }

            object EditAd: Owner("owner_ad/edit") {
                val user_type = UserType.OWNER
                val screen_mode = ScreenMode.EDIT
                val screen_feature = ScreenFeature.AD

            }

        }

        sealed class Tenant (route: String) : Screens(route) {

            object CreateProfile: Tenant("tenant_profile/create") {
                val user_type = UserType.TENANT
                val screen_mode = ScreenMode.CREATE
            }
            object EditProfile: Tenant("tenant_profile/edit") {
                val user_type = UserType.TENANT
                val screen_mode = ScreenMode.EDIT
            }

        }
    }

}



