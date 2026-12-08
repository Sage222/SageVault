package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.SageVaultViewModel
import com.example.ui.components.DeleteCardConfirmDialog
import com.example.ui.components.RenameCardDialog
import com.example.ui.screens.AddEditCardDialog
import com.example.ui.screens.CategoryEditorDialog
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.ScannerPassModal
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VaultHomeScreen
import com.example.ui.theme.SageVaultTheme
import com.example.util.AppIcons

enum class SageVaultTab(val route: String, val label: String) {
  VAULT("vault", "Vault"),
  FAVORITES("favorites", "Favorites"),
  SETTINGS("settings", "Settings")
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      SageVaultTheme {
        SageVaultApp()
      }
    }
  }
}

@Composable
fun SageVaultApp(
  viewModel: SageVaultViewModel = viewModel(factory = SageVaultViewModel.Factory)
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()

  var currentTab by rememberSaveable { mutableStateOf(SageVaultTab.VAULT) }
  var selectedPassCardId by rememberSaveable { mutableStateOf<Long?>(null) }
  var cardToRenameId by rememberSaveable { mutableStateOf<Long?>(null) }
  var cardToDeleteId by rememberSaveable { mutableStateOf<Long?>(null) }
  var cardBeingEditedId by rememberSaveable { mutableStateOf<Long?>(null) }
  var showAddEditDialog by rememberSaveable { mutableStateOf(false) }
  var showQuickNewCategoryDialog by rememberSaveable { mutableStateOf(false) }

  // Keep selected/active cards reactive to database updates & safe across rotation
  val activePassCard = remember(uiState.allCards, selectedPassCardId) {
    selectedPassCardId?.let { id -> uiState.allCards.find { it.id == id } }
  }
  val cardToRename = remember(uiState.allCards, cardToRenameId) {
    cardToRenameId?.let { id -> uiState.allCards.find { it.id == id } }
  }
  val cardToDelete = remember(uiState.allCards, cardToDeleteId) {
    cardToDeleteId?.let { id -> uiState.allCards.find { it.id == id } }
  }
  val cardBeingEdited = remember(uiState.allCards, cardBeingEditedId) {
    cardBeingEditedId?.let { id -> uiState.allCards.find { it.id == id } }
  }

  // Handle back button when on secondary tabs
  if (currentTab != SageVaultTab.VAULT) {
    BackHandler {
      currentTab = SageVaultTab.VAULT
    }
  }

  Scaffold(
    modifier = Modifier.fillMaxSize(),
    contentWindowInsets = WindowInsets.safeDrawing,
    containerColor = MaterialTheme.colorScheme.background,
    bottomBar = {
      NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("bottom_navigation_bar")
      ) {
        NavigationBarItem(
          selected = currentTab == SageVaultTab.VAULT,
          onClick = { currentTab = SageVaultTab.VAULT },
          icon = {
            Icon(
              imageVector = AppIcons.CreditCard,
              contentDescription = "Vault"
            )
          },
          label = { Text("Vault") },
          modifier = Modifier.testTag("nav_tab_vault")
        )

        NavigationBarItem(
          selected = currentTab == SageVaultTab.FAVORITES,
          onClick = { currentTab = SageVaultTab.FAVORITES },
          icon = {
            Icon(
              imageVector = if (currentTab == SageVaultTab.FAVORITES) {
                Icons.Filled.Star
              } else {
                AppIcons.StarBorder
              },
              contentDescription = "Favorites"
            )
          },
          label = { Text("Favorites") },
          modifier = Modifier.testTag("nav_tab_favorites")
        )

        NavigationBarItem(
          selected = currentTab == SageVaultTab.SETTINGS,
          onClick = { currentTab = SageVaultTab.SETTINGS },
          icon = {
            Icon(
              imageVector = Icons.Filled.Settings,
              contentDescription = "Settings"
            )
          },
          label = { Text("Settings") },
          modifier = Modifier.testTag("nav_tab_settings")
        )
      }
    },
    floatingActionButton = {
      if (currentTab != SageVaultTab.SETTINGS) {
        ExtendedFloatingActionButton(
          onClick = {
            cardBeingEditedId = null
            showAddEditDialog = true
          },
          icon = {
            Icon(
              imageVector = AppIcons.AddCard,
              contentDescription = "Add Physical Card"
            )
          },
          text = { Text("Add Card") },
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
          modifier = Modifier.testTag("fab_add_card")
        )
      }
    }
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
    ) {
      when (currentTab) {
        SageVaultTab.VAULT -> {
          VaultHomeScreen(
            uiState = uiState,
            onSearchQueryChange = viewModel::setSearchQuery,
            onSelectCategory = viewModel::selectCategory,
            onCardClick = { card -> selectedPassCardId = card.id },
            onAddCardClick = {
              cardBeingEditedId = null
              showAddEditDialog = true
            },
            onAddCategoryClick = { showQuickNewCategoryDialog = true },
            onNavigateToFavoritesReorder = { currentTab = SageVaultTab.FAVORITES }
          )
        }

        SageVaultTab.FAVORITES -> {
          FavoritesScreen(
            favoriteCards = uiState.favoriteCards,
            onCardClick = { card -> selectedPassCardId = card.id },
            onRenameCard = { card -> cardToRenameId = card.id },
            onDeleteCard = { card -> cardToDeleteId = card.id },
            onMoveUp = { index -> viewModel.moveFavorite(index, index - 1) },
            onMoveDown = { index -> viewModel.moveFavorite(index, index + 1) },
            onMoveToTop = { cardId -> viewModel.moveFavoriteToTop(cardId) },
            onUnfavorite = viewModel::toggleFavorite
          )
        }

        SageVaultTab.SETTINGS -> {
          SettingsScreen(
            categories = uiState.categories,
            allCards = uiState.allCards,
            onSelectCategoryFilter = { categoryId ->
              viewModel.selectCategory(categoryId)
              currentTab = SageVaultTab.VAULT
            },
            onSaveCategory = { category -> viewModel.saveCategory(category) },
            onDeleteCategory = viewModel::deleteCategory,
            onRestoreBackup = viewModel::restoreFromBackup
          )
        }
      }
    }
  }

  // Fullscreen Scanner Pass & Card Photo Modal
  if (activePassCard != null) {
    val category = uiState.categories.find { it.id == activePassCard.categoryId }
    ScannerPassModal(
      card = activePassCard,
      category = category,
      onDismiss = { selectedPassCardId = null },
      onToggleFavorite = { viewModel.toggleFavorite(activePassCard) },
      onRenameClick = { cardToRenameId = activePassCard.id },
      onEditClick = {
        cardBeingEditedId = activePassCard.id
        showAddEditDialog = true
      },
      onUpdateCard = { updatedCard ->
        viewModel.saveCard(updatedCard)
      },
      onDeleteCard = {
        val target = activePassCard
        selectedPassCardId = null
        viewModel.deleteCard(target)
      }
    )
  }

  // Add / Edit Card Dialog
  if (showAddEditDialog) {
    AddEditCardDialog(
      initialCard = cardBeingEdited,
      categories = uiState.categories,
      onDismiss = {
        showAddEditDialog = false
        cardBeingEditedId = null
      },
      onSaveCard = { savedCard ->
        viewModel.saveCard(savedCard) { newId ->
          showAddEditDialog = false
          cardBeingEditedId = null
          selectedPassCardId = newId
        }
      },
      onOpenNewCategoryDialog = { showQuickNewCategoryDialog = true }
    )
  }

  // Quick Rename Dialog
  if (cardToRename != null) {
    RenameCardDialog(
      card = cardToRename,
      onDismiss = { cardToRenameId = null },
      onConfirmRename = { newName ->
        viewModel.renameCard(cardToRename.id, newName)
        cardToRenameId = null
      }
    )
  }

  // Delete Card Confirmation Dialog (from Favorites list)
  if (cardToDelete != null) {
    DeleteCardConfirmDialog(
      card = cardToDelete,
      onDismiss = { cardToDeleteId = null },
      onConfirmDelete = {
        val target = cardToDelete
        if (selectedPassCardId == target.id) {
          selectedPassCardId = null
        }
        viewModel.deleteCard(target)
        cardToDeleteId = null
      }
    )
  }

  // Quick New Custom Category Dialog
  if (showQuickNewCategoryDialog) {
    CategoryEditorDialog(
      initialCategory = null,
      onDismiss = { showQuickNewCategoryDialog = false },
      onSave = { newCategory ->
        viewModel.saveCategory(newCategory)
        showQuickNewCategoryDialog = false
      }
    )
  }
}
