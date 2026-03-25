package com.example.roommatehub

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.roommatehub.ui.screens.*
import com.example.roommatehub.utils.Screens

import com.example.roommatehub.utils.ListingDataClass

//---------Dados para teste do listing-----------//
private val images = listOf (
    Pair(R.drawable.imagem_ap, "imagem_1"),
    Pair(R.drawable.imagem_ap2, "imagem_2"),
    Pair(R.drawable.imagem_ap3, "imagem_3"),
    Pair(R.drawable.imagem_ap4, "imagem_4"),
    Pair(R.drawable.imagem_ap2, "imagem_5"),
    Pair(R.drawable.imagem_ap3, "imagem_6"),
    Pair(R.drawable.imagem_ap4, "imagem_7"),
    Pair(R.drawable.imagem_ap2, "imagem_8"),
    Pair(R.drawable.imagem_ap3, "imagem_9"),
    Pair(R.drawable.imagem_ap4, "imagem_10")
)
private val listingDataValues  = Pair(
    listOf(
        "Curitiba",
        "Centro",
        "135m²"
    ),
    listOf(
        "Cauê Piesanti dos Santos",
        "23",
        "Masculino"
    )
)

//---------Dados para teste do listing feed--------//

private val listing = ListingDataClass(images,listingDataValues)
private val listingList = listOf(listing,listing,listing,listing,listing)

@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = Screens.ENTRY_SCREEN) {

    //============TESTANDO===========//

//    NavHost(navController = navController, startDestination = Screens.GET_CEP_SCREEN) {

    //===============================//

        composable(Screens.ENTRY_SCREEN) {
            EntryScreen(navController = navController)
        }
        composable(Screens.LOGIN_SCREEN) {
            LoginScreen(navController = navController)
        }
        composable(Screens.RECOVERY_PASSWORD_REQUEST_SCREEN) {
            RecoveryPasswordRequestScreen(navController = navController)
        }
        composable(Screens.RECOVERY_PASSWORD_RECEIVE_CODE_SCREEN) {
            RecoveryPasswordReceiveCodeScreen(navController = navController)
        }
        composable(Screens.RECOVERY_PASSWORD_NEW_PASSWORD_SCREEN) {
            RecoveryPasswordNewPasswordScreen(navController = navController)
        }
        composable(Screens.CHOOSE_ACCOUNT_TYPE_SCREEN) {
            ChooseAccountTypeScreen(navController = navController)
        }
        composable(Screens.OWNER_FILL_PERSONAL_DATA_SCREEN) {
            OwnerFillPersonalDataScreen(navController = navController)
        }
        composable(Screens.OWNER_EDIT_PERSONAL_DATA_SCREEN)
        {
            OwnerEditPersonalDataScreen(navController = navController)
        }
        composable(Screens.OWNER_FILL_PROPERTY_DATA_SCREEN)
        {
            OwnerFillPropertyDataScreen(navController = navController)
        }
        composable(Screens.OWNER_PRE_VIEW_LISTING_SCREEN) {
            OwnerPreViewListingScreen(navController = navController)
        }
        composable(Screens.OWNER_CREATE_ACCOUNT_SCREEN) {
            OwnerCreateAccountScreen(navController = navController)
        }
        composable(Screens.OWNER_MAIN_SCREEN) {
            OwnerMainScreen(navController = navController)
        }
        composable(Screens.TENANT_FILL_PERSONAL_DATA_SCREEN) {
            TenantFillPersonalDataScreen(navController = navController)
        }
        composable(Screens.TENANT_CREATE_ACCOUNT_SCREEN) {
            TenantCreateAccountScreen(navController = navController)
        }
        composable(Screens.TENANT_MAIN_SCREEN) {
            TenantMainScreen(navController = navController)
        }
        composable(Screens.TENANT_EDIT_PERSONAL_DATA_SCREEN)
        {
            TenantEditPersonalDataScreen(navController = navController)
        }
//        composable(Screens.TENANT_REQUESTS_SCREEN)
//        {
//            TenantRequestsScreen(navController = navController)
//        }
        composable(Screens.OWNER_CREATE_LISTING_SCREEN) {
            OwnerCreateListingScreen(navController = navController)
        }
        composable(Screens.OWNER_EDIT_LISTING_SCREEN)
        {
            OwnerEditListingScreen(navController = navController)
        }
//        composable(Screens.OWNER_CONFIRMATION_SCREEN)
//        {
//            OwnerConfirmationScreen(navController = navController)
//        }

        //Fazer inclusão e lógica das rotas e mudança de telas --> Passar parâmetros e funções de lambda

//        composable(Routes.Screens.Owner.CreateProfile.route)
////        {
//            OwnerFillPersonalDataScreen(navController)
//
//        }

        composable(Screens.GET_CEP_SCREEN)
        {
            GetCEPScreen(navController = navController)
        }
    }


}

