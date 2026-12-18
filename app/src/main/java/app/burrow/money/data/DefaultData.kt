package app.burrow.money.data

import app.burrow.money.R
import app.burrow.money.Strings

/** Default categories in picker order: name, icon, hue. Names are written in the app language of the first open. */
internal val EXPENSE_CATEGORIES = listOf(
    Triple(R.string.cat_food, "restaurant", 28f),
    Triple(R.string.cat_groceries, "shopping_cart", 140f),
    Triple(R.string.cat_transport, "directions_car", 215f),
    Triple(R.string.cat_shopping, "local_mall", 318f),
    Triple(R.string.cat_bills, "bolt", 192f),
    Triple(R.string.cat_rent, "home", 50f),
    Triple(R.string.cat_health, "favorite", 10f),
    Triple(R.string.cat_entertainment, "movie", 275f),
    Triple(R.string.cat_travel, "flight", 168f),
    Triple(R.string.cat_education, "school", 245f),
    Triple(R.string.cat_gifts, "redeem", 345f),
    Triple(R.string.cat_fees, "percent", 245f),
    Triple(R.string.cat_other, "category", 95f),
)
private val INCOME_CATEGORIES = listOf(
    Triple(R.string.cat_salary, "payments", 140f),
    Triple(R.string.cat_interest, "percent", 192f),
    Triple(R.string.cat_other_income, "category", 95f),
)

fun defaultCategories(strings: Strings): List<CategoryEntity> =
    EXPENSE_CATEGORIES.mapIndexed { i, (name, icon, hue) -> CategoryEntity(name = strings(name), kind = CategoryKind.EXPENSE, icon = icon, colorHue = hue, sortOrder = i) } +
        INCOME_CATEGORIES.mapIndexed { i, (name, icon, hue) -> CategoryEntity(name = strings(name), kind = CategoryKind.INCOME, icon = icon, colorHue = hue, sortOrder = 100 + i) }
