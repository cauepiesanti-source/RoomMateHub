package com.example.roommatehub.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.roommatehub.ui.theme.DarkModeToggle
import com.example.roommatehub.ui.theme.RoomMateDimensions as Dim
import kotlinx.coroutines.launch

internal data class RoomMateDestination(
    val title: String,
    val icon: ImageVector,
    val pendingCount: Int? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomMateTopBar(
    title: String,
    navigationIcon: @Composable () -> Unit,
    actions: @Composable RowScope.() -> Unit = {}
) {
    TopAppBar(
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
        },
        navigationIcon = navigationIcon,
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            navigationIconContentColor = MaterialTheme.colorScheme.primary,
            actionIconContentColor = MaterialTheme.colorScheme.primary
        )
    )
}

/** Both account types share the same chrome; each owns its screen state. */
@Composable
internal fun RoomMateMainNavigation(
    accountLabel: String,
    destinations: List<RoomMateDestination>,
    selectedIndex: Int,
    drawerState: DrawerState,
    onSelect: (Int) -> Unit,
    onProfile: () -> Unit,
    onSignOutRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val scope = rememberCoroutineScope()
    ModalNavigationDrawer(
        modifier = modifier,
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(0.9f),
                drawerShape = RoundedCornerShape(topEnd = Dim.cardRadius, bottomEnd = Dim.cardRadius),
                drawerContainerColor = MaterialTheme.colorScheme.surface
            ) {
                RoomMateDrawerContent(
                    accountLabel = accountLabel,
                    destinations = destinations,
                    selectedIndex = selectedIndex,
                    onSelect = { index ->
                        onSelect(index)
                        scope.launch { drawerState.close() }
                    },
                    onProfile = {
                        scope.launch {
                            drawerState.close()
                            onProfile()
                        }
                    },
                    onSignOutRequest = onSignOutRequest
                )
            }
        }
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                RoomMateTopBar(
                    title = destinations[selectedIndex].title,
                    navigationIcon = {
                        IconButton(onClick = {
                            scope.launch {
                                if (drawerState.isClosed) drawerState.open() else drawerState.close()
                            }
                        }) {
                            Icon(Icons.Filled.Menu, contentDescription = "Abrir menu")
                        }
                    },
                    actions = {
                        IconButton(onClick = onProfile) {
                            Icon(Icons.Filled.AccountCircle, contentDescription = "Perfil do Usuário")
                        }
                    }
                )
            }
        ) { paddingValues ->
            Box(
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                content()
            }
        }
    }
}

@Composable
internal fun RoomMateDrawerContent(
    accountLabel: String,
    destinations: List<RoomMateDestination>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onProfile: () -> Unit,
    onSignOutRequest: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val viewportHeight = maxHeight
        Column(
            modifier = Modifier.fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = viewportHeight)
                .padding(Dim.itemSpacing),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(Dim.smallSpacing)) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(Dim.cardRadius),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ) {
                    Column(
                        modifier = Modifier.padding(Dim.itemSpacing),
                        verticalArrangement = Arrangement.spacedBy(Dim.smallSpacing)
                    ) {
                        Surface(
                            modifier = Modifier.size(48.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Filled.AccountCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                        Text("RoomMateHub", style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold)
                        Text(accountLabel, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Text(
                    "Menu",
                    modifier = Modifier.padding(start = Dim.smallSpacing, top = Dim.itemSpacing),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                destinations.forEachIndexed { index, destination ->
                    NavigationDrawerItem(
                        label = { Text(destination.title) },
                        selected = selectedIndex == index,
                        onClick = { onSelect(index) },
                        icon = { Icon(destination.icon, contentDescription = null) },
                        badge = if (destination.pendingCount != null) {
                            { Text(destination.pendingCount.toString()) }
                        } else null,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(Dim.buttonRadius),
                        colors = NavigationDrawerItemDefaults.colors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedBadgeColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
                NavigationDrawerItem(
                    label = { Text("Dados pessoais") },
                    selected = false,
                    onClick = onProfile,
                    icon = { Icon(Icons.Filled.AccountCircle, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(Dim.buttonRadius)
                )
            }
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = Dim.sectionSpacing),
                verticalArrangement = Arrangement.spacedBy(Dim.smallSpacing)
            ) {
                HorizontalDivider()
                Text(
                    "Aparência",
                    modifier = Modifier.padding(start = Dim.smallSpacing, top = Dim.smallSpacing),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                DarkModeToggle()
                HorizontalDivider()
                TextButton(
                    onClick = onSignOutRequest,
                    modifier = Modifier.fillMaxWidth().heightIn(min = Dim.compactActionHeight),
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    shape = RoundedCornerShape(Dim.buttonRadius)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Dim.actionSpacing)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                        Text("Sair da conta", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}
