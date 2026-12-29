package com.example

import android.app.Application
import android.content.Context
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppSettings
import com.example.data.local.AthillaDatabase
import com.example.data.local.HomeInventoryEntity
import com.example.data.local.PurchaseHistoryEntity
import com.example.data.local.ShoppingCategory
import com.example.data.local.ShoppingItemEntity
import com.example.data.repository.AthillaRepository
import com.example.data.repository.RestockSelectionItem
import com.example.ui.components.AthillaBottomNavigationBar
import com.example.ui.components.BottomNavTab
import com.example.ui.screens.shopping.ShoppingModuleScreen
import com.example.ui.theme.AthillaTheme
import com.example.ui.viewmodel.AthillaViewModel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import android.os.Looper
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ShoppingUiFlowTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: AthillaDatabase
    private lateinit var repository: AthillaRepository

    @Before
    fun setup() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        context = app
        context.deleteDatabase("compras_ui_flow_test.db")
        db = Room.databaseBuilder(context, AthillaDatabase::class.java, "compras_ui_flow_test.db")
            .allowMainThreadQueries()
            .build()
        repository = AthillaRepository(db)
    }

    @After
    fun tearDown() {
        if (db.isOpen) db.close()
        context.deleteDatabase("compras_ui_flow_test.db")
    }

    private fun mountShoppingScreen() {
        composeRule.setContent {
            val shoppingItems by repository.shoppingItems.collectAsState(initial = emptyList())
            val homeInventory by repository.homeInventory.collectAsState(initial = emptyList())
            val purchaseHistory by repository.purchaseHistory.collectAsState(initial = emptyList())
            AthillaTheme {
                ShoppingModuleScreen(
                    shoppingItems = shoppingItems,
                    homeInventory = homeInventory,
                    purchaseHistory = purchaseHistory,
                    settings = AppSettings(),
                    onBackToHome = {},
                    onSaveShoppingItem = { item -> runBlocking { repository.saveShoppingItem(item) } },
                    onDeleteShoppingItem = { item -> runBlocking { repository.deleteShoppingItem(item) } },
                    onUncheckShoppingItem = { item -> runBlocking { repository.saveShoppingItem(item.copy(isPurchased = false)) } },
                    onCompleteShoppingPurchase = { item, paid, toInv, exp, remove ->
                        runBlocking {
                            repository.completeShoppingPurchase(item, paid, toInv, exp, remove)
                        }
                    },
                    onSaveInventoryItem = { item -> runBlocking { repository.saveInventoryItem(item) } },
                    onDeleteInventoryItem = { item -> runBlocking { repository.deleteInventoryItem(item) } },
                    onAdjustInventoryQuantity = { item, delta ->
                        runBlocking { repository.adjustInventoryQuantity(item, delta) }
                    },
                    onAddInventoryToShoppingList = { item, qty, cb ->
                        val added = runBlocking { repository.addInventoryItemToShoppingList(item, qty) }
                        cb(added)
                    },
                    onAddRestockSelections = { selections, cb ->
                        val count = runBlocking { repository.addRestockSelectionsToShoppingList(selections) }
                        cb(count)
                    },
                    onSavePurchaseHistory = { entry -> runBlocking { repository.savePurchaseHistory(entry) } },
                    onDeletePurchaseHistory = { entry -> runBlocking { repository.deletePurchaseHistory(entry) } },
                    onUpdateRestockSettings = { _, _, _ -> },
                    onSendRestockTestNotification = { Result.success(Unit) },
                    bottomPadding = PaddingValues()
                )
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun shoppingListAddEditMarkPurchasedDeleteAndVerifyHistoryAndInventory(): Unit = runBlocking {
        mountShoppingScreen()

        // 1. Add item via + Adicionar button
        composeRule.onNodeWithTag("shopping_add_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("shopping_item_name_input").performTextInput("Fralda M")
        composeRule.onNodeWithTag("shopping_item_qty_input").performTextClearance()
        composeRule.onNodeWithTag("shopping_item_qty_input").performTextInput("2")
        composeRule.onNodeWithTag("shopping_item_unit_input").performTextClearance()
        composeRule.onNodeWithTag("shopping_item_unit_input").performTextInput("pacote")
        composeRule.onNodeWithTag("shopping_item_notes_input").performTextInput("Noturna")
        composeRule.onNodeWithTag("shopping_item_save_button").performClick()
        composeRule.waitForIdle()

        val savedItems = db.shoppingItemDao().getAllOnce()
        assertEquals(1, savedItems.size)
        val itemId = savedItems.first().id
        assertEquals("Fralda M", savedItems.first().name)
        assertEquals(2.0, savedItems.first().quantity, 0.001)
        assertEquals("Noturna", savedItems.first().notes)
        composeRule.onNodeWithTag("shopping_row_$itemId").assertIsDisplayed()

        // 2. Edit item
        composeRule.onNodeWithTag("shopping_edit_$itemId").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("shopping_item_name_input").performTextClearance()
        composeRule.onNodeWithTag("shopping_item_name_input").performTextInput("Fralda M Premium")
        composeRule.onNodeWithTag("shopping_item_save_button").performClick()
        composeRule.waitForIdle()

        assertEquals("Fralda M Premium", db.shoppingItemDao().getAllOnce().first().name)
        composeRule.onNodeWithText("Fralda M Premium").assertIsDisplayed()

        // 3. Mark as purchased -> confirm purchase -> check History & Inventory
        composeRule.onNodeWithTag("shopping_check_$itemId").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("confirm_purchase_price_input").performTextInput("89,90")
        composeRule.onNodeWithTag("confirm_purchase_button").performClick()
        composeRule.waitForIdle()

        assertTrue(db.shoppingItemDao().getAllOnce().first().isPurchased)
        assertEquals(1, db.purchaseHistoryDao().getAllOnce().size)
        assertEquals(1, db.homeInventoryDao().getAllOnce().size)

        // Open Histórico tab and verify product & price appear
        composeRule.onNodeWithTag("shopping_tab_historico").performClick()
        composeRule.waitForIdle()
        val historyId = db.purchaseHistoryDao().getAllOnce().first().id
        composeRule.onNodeWithTag("history_card_$historyId").assertIsDisplayed()
        composeRule.onNodeWithText("Fralda M Premium").assertIsDisplayed()

        // Return to Lista and delete the item
        composeRule.onNodeWithTag("shopping_tab_lista").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("shopping_delete_$itemId").performClick()
        composeRule.waitForIdle()
        assertTrue(db.shoppingItemDao().getAllOnce().isEmpty())
    }

    @Test
    fun allEightCategoriesOpenDialogAndAllowAddingProductInCategory(): Unit = runBlocking {
        mountShoppingScreen()

        // Verify every single one of the 8 category buttons opens the detail dialog
        for (cat in ShoppingCategory.all) {
            composeRule.onNodeWithTag("shopping_category_${cat.lowercase()}")
                .performScrollTo()
                .performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("category_detail_dialog").assertIsDisplayed()
            composeRule.onNodeWithTag("category_detail_close").performClick()
            composeRule.waitForIdle()
        }

        // Open Farmácia category and add a product directly in Farmácia
        composeRule.onNodeWithTag("shopping_category_farmacia")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("category_detail_add_shopping").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("shopping_item_name_input").performTextInput("Soro Fisiológico")
        composeRule.onNodeWithTag("shopping_item_save_button").performClick()
        composeRule.waitForIdle()

        val saved = db.shoppingItemDao().getAllOnce()
        assertEquals(1, saved.size)
        assertEquals("Soro Fisiológico", saved.first().name)
        assertEquals(ShoppingCategory.FARMACIA, saved.first().category)
        assertTrue(composeRule.onAllNodesWithText("Soro Fisiológico").fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun verTudoOpensCompleteInventoryAndSupportsAddAdjustEditDelete(): Unit = runBlocking {
        mountShoppingScreen()

        // Tap "Ver tudo" on Lista de Compras -> opens Estoque em Casa
        composeRule.onNodeWithTag("shopping_view_all_inventory")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("inventory_add_button").assertIsDisplayed()

        // Add inventory item with quantity, unit, expiration date
        composeRule.onNodeWithTag("inventory_add_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("inventory_name_input").performTextInput("Lenço Umedecido")
        composeRule.onNodeWithTag("inventory_qty_input").performTextClearance()
        composeRule.onNodeWithTag("inventory_qty_input").performTextInput("2")
        composeRule.onNodeWithTag("inventory_unit_input").performTextClearance()
        composeRule.onNodeWithTag("inventory_unit_input").performTextInput("pacote")
        composeRule.onNodeWithTag("inventory_exp_input").performTextInput("20/08/2027")
        composeRule.onNodeWithTag("inventory_save_button").performClick()
        composeRule.waitForIdle()

        val inv = db.homeInventoryDao().getAllOnce().first()
        assertEquals("Lenço Umedecido", inv.name)
        assertEquals(2.0, inv.quantity, 0.001)
        assertTrue("Expiration date should be parsed", inv.expirationDateMillis != null)

        // Increment (+) and decrement (-) quantity
        composeRule.onNodeWithTag("inventory_inc_${inv.id}").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(3.0, db.homeInventoryDao().getAllOnce().first().quantity, 0.001)

        composeRule.onNodeWithTag("inventory_dec_${inv.id}").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(2.0, db.homeInventoryDao().getAllOnce().first().quantity, 0.001)

        // Edit inventory item
        composeRule.onNodeWithTag("inventory_edit_${inv.id}").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("inventory_name_input").performTextClearance()
        composeRule.onNodeWithTag("inventory_name_input").performTextInput("Lenço Hipoalergênico")
        composeRule.onNodeWithTag("inventory_save_button").performClick()
        composeRule.waitForIdle()
        assertEquals("Lenço Hipoalergênico", db.homeInventoryDao().getAllOnce().first().name)

        // Delete inventory item
        composeRule.onNodeWithTag("inventory_delete_${inv.id}").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(db.homeInventoryDao().getAllOnce().isEmpty())
    }

    @Test
    fun reposicaoAllowsSelectingProductsSettingDesiredQuantityAndAddingToShoppingList(): Unit = runBlocking {
        // Seed one inventory item + one historical purchase (not in inventory)
        val stockId = repository.saveInventoryItem(
            HomeInventoryEntity(
                name = "Shampoo Infantil",
                category = ShoppingCategory.HIGIENE,
                quantity = 1.0,
                minQuantity = 2.0,
                unit = "unidade"
            )
        )
        val pastCal = Calendar.getInstance().apply { add(Calendar.MONTH, -2) }
        repository.savePurchaseHistory(
            PurchaseHistoryEntity(
                productName = "Pomada Preventiva",
                category = ShoppingCategory.FARMACIA,
                quantity = 1.0,
                unit = "unidade",
                amountPaidCents = 2990L,
                purchaseDateMillis = pastCal.timeInMillis
            )
        )

        mountShoppingScreen()

        // Verify Histórico immediately shows older purchase (default period = ALL)
        composeRule.onNodeWithTag("shopping_tab_historico").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Pomada Preventiva").assertIsDisplayed()

        // Switch to Reposição tab
        composeRule.onNodeWithTag("shopping_tab_reposicao").performClick()
        composeRule.waitForIdle()

        // Select Shampoo Infantil, increase desired quantity from 1 -> 3, and add selected to Lista de Compras
        composeRule.onNodeWithTag("restock_select_$stockId").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("restock_qty_inc_$stockId").performScrollTo().performClick()
        composeRule.onNodeWithTag("restock_qty_inc_$stockId").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("restock_add_selected_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Verify persisted in Lista de Compras with exact desired quantity = 3.0
        val listItems = db.shoppingItemDao().getAllOnce()
        assertEquals(1, listItems.size)
        assertEquals("Shampoo Infantil", listItems.first().name)
        assertEquals(3.0, listItems.first().quantity, 0.001)

        // Switch to Lista de Compras and confirm it is rendered immediately
        composeRule.onNodeWithTag("shopping_tab_lista").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Shampoo Infantil").assertIsDisplayed()
    }

    @Test
    fun bottomNavigationBarAllFiveButtonsExecuteDestinations(): Unit {
        var selected by mutableStateOf<BottomNavTab?>(BottomNavTab.SHOPPING)
        var centerClicks = 0

        composeRule.setContent {
            AthillaTheme {
                AthillaBottomNavigationBar(
                    selectedTab = selected,
                    onSelectTab = { selected = it },
                    onCenterPlusClick = { centerClicks++ }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_home_button").performClick()
        assertEquals(BottomNavTab.HOME, selected)

        composeRule.onNodeWithTag("nav_vaccines_button").performClick()
        assertEquals(BottomNavTab.VACCINES, selected)

        composeRule.onNodeWithTag("nav_center_plus_button").performClick()
        assertEquals(1, centerClicks)

        composeRule.onNodeWithTag("nav_shopping_button").performClick()
        assertEquals(BottomNavTab.SHOPPING, selected)

        composeRule.onNodeWithTag("nav_savings_button").performClick()
        assertEquals(BottomNavTab.SAVINGS, selected)
    }

    @Test
    fun dataPersistsOnDiskAcrossDatabaseCloseAndReopen(): Unit = runBlocking {
        repository.saveShoppingItem(
            ShoppingItemEntity(
                name = "Fralda G",
                category = ShoppingCategory.FRALDAS,
                quantity = 3.0,
                unit = "pacote",
                notes = "Dia e noite"
            )
        )
        repository.saveInventoryItem(
            HomeInventoryEntity(
                name = "Sabonete Líquido",
                category = ShoppingCategory.HIGIENE,
                quantity = 2.0,
                minQuantity = 1.0,
                unit = "frasco"
            )
        )
        repository.addRestockSelectionsToShoppingList(
            listOf(
                RestockSelectionItem(
                    name = "Sabonete Líquido",
                    category = ShoppingCategory.HIGIENE,
                    quantity = 2.0,
                    unit = "frasco"
                )
            )
        )
        repository.savePurchaseHistory(
            PurchaseHistoryEntity(
                productName = "Termômetro Digital",
                category = ShoppingCategory.FARMACIA,
                quantity = 1.0,
                unit = "unidade",
                amountPaidCents = 4590L,
                purchaseDateMillis = System.currentTimeMillis()
            )
        )

        // Close DB completely to simulate closing the app
        db.close()

        // Reopen DB from same disk file
        db = Room.databaseBuilder(context, AthillaDatabase::class.java, "compras_ui_flow_test.db")
            .allowMainThreadQueries()
            .build()

        val persistedShopping = db.shoppingItemDao().getAllOnce()
        val persistedInventory = db.homeInventoryDao().getAllOnce()
        val persistedHistory = db.purchaseHistoryDao().getAllOnce()

        assertEquals(2, persistedShopping.size)
        assertTrue(persistedShopping.any { it.name == "Fralda G" && it.quantity == 3.0 })
        assertTrue(persistedShopping.any { it.name == "Sabonete Líquido" && it.quantity == 2.0 })
        assertEquals(1, persistedInventory.size)
        assertEquals("Sabonete Líquido", persistedInventory.first().name)
        assertEquals(1, persistedHistory.size)
        assertEquals("Termômetro Digital", persistedHistory.first().productName)
    }

    @Test
    fun fullShellAthillaUniverseAppShoppingButtonsRespondToClicksWithoutOverlayBlocking(): Unit {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = AthillaViewModel(app)

        fun waitForCondition(condition: () -> Boolean) {
            composeRule.waitUntil(timeoutMillis = 10_000) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                if (condition()) true else {
                    Thread.sleep(20)
                    Shadows.shadowOf(Looper.getMainLooper()).idle()
                    condition()
                }
            }
        }

        composeRule.setContent {
            AthillaTheme {
                AthillaUniverseApp(viewModel = vm)
            }
        }
        composeRule.waitForIdle()

        // Navigate to Compras via real bottom navigation bar inside StarryNightBackground + Scaffold
        composeRule.onNodeWithTag("nav_shopping_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("shopping_add_button").assertIsDisplayed()

        // Add product with quantity & estimated price
        composeRule.onNodeWithTag("shopping_add_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("shopping_item_name_input").performScrollTo().performTextInput("Fralda RN")
        composeRule.onNodeWithTag("shopping_item_qty_input").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("shopping_item_qty_input").performTextInput("2")
        composeRule.onNodeWithTag("shopping_item_price_input").performScrollTo().performTextInput("49.90")
        composeRule.onNodeWithTag("shopping_item_save_button").performClick()
        waitForCondition { vm.shoppingItems.value.any { it.name == "Fralda RN" } }

        val created = vm.shoppingItems.value.first { it.name == "Fralda RN" }
        assertEquals(4990L, created.estimatedPriceCents)
        assertEquals(2.0, created.quantity, 0.001)

        // Edit quantity and price
        composeRule.onNodeWithTag("shopping_edit_${created.id}").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("shopping_item_qty_input").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("shopping_item_qty_input").performTextInput("3")
        composeRule.onNodeWithTag("shopping_item_price_input").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("shopping_item_price_input").performTextInput("79,50")
        composeRule.onNodeWithTag("shopping_item_save_button").performClick()
        waitForCondition {
            vm.shoppingItems.value.any { it.id == created.id && it.quantity == 3.0 && it.estimatedPriceCents == 7950L }
        }

        // Check -> Confirmar compra
        composeRule.onNodeWithTag("shopping_check_${created.id}").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("confirm_purchase_button").performClick()
        waitForCondition { vm.shoppingItems.value.any { it.id == created.id && it.isPurchased } }

        // Uncheck (Desmarcar compra)
        composeRule.onNodeWithTag("shopping_check_${created.id}").performScrollTo().performClick()
        waitForCondition { vm.shoppingItems.value.any { it.id == created.id && !it.isPurchased } }
        assertFalse(vm.shoppingItems.value.first { it.id == created.id }.isPurchased)

        // Switch across all 4 Compras tabs inside the full app shell
        composeRule.onNodeWithTag("shopping_tab_estoque").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("inventory_add_button").assertIsDisplayed()

        composeRule.onNodeWithTag("shopping_tab_historico").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("history_add_button").assertIsDisplayed()

        composeRule.onNodeWithTag("shopping_tab_reposicao").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("shopping_tab_lista").performClick()
        composeRule.waitForIdle()

        // Delete item cleanly
        composeRule.onNodeWithTag("shopping_delete_${created.id}").performScrollTo().performClick()
        waitForCondition { vm.shoppingItems.value.none { it.id == created.id } }
    }
}
