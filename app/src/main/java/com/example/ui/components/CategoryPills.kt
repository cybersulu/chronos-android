package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CountdownCategories
import com.example.ui.theme.isChronosLightTheme
import com.example.ui.theme.readableOnSurface

data class CategoryCountItem(
    val name: String,
    val count: Int
)

@Composable
fun CategoryFilterBar(
    categoryCounts: List<CategoryCountItem>,
    selectedCategory: String,
    onCategorySelected: (String) -> Unit,
    onAddCategoryClick: (() -> Unit)? = null,
    onManageCategoriesClick: (() -> Unit)? = null,
    onEditSelectedCategory: ((String) -> Unit)? = null,
    compact: Boolean = false,
    horizontalPadding: Dp = 16.dp,
    modifier: Modifier = Modifier
) {
    // Keep at least 48.dp height for accessible touch targets even in compact landscape view
    val pillHeight = if (compact) 48.dp else 54.dp
    val pillCorner = if (compact) 15.dp else 18.dp
    val pillInnerPadding = if (compact) 12.dp else 16.dp
    val iconSize = if (compact) 19.dp else 22.dp
    val labelFontSize = if (compact) 14.sp else 16.sp
    val verticalPadding = if (compact) 4.dp else 10.dp
    val isLight = isChronosLightTheme

    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = verticalPadding)
            .testTag("category_filter_bar"),
        contentPadding = PaddingValues(horizontal = horizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items(categoryCounts, key = { it.name }) { item ->
            val isSelected = item.name.equals(selectedCategory, ignoreCase = true)
            val rawCategoryColor = if (item.name == CountdownCategories.ALL) {
                MaterialTheme.colorScheme.primary
            } else {
                Color(CountdownCategories.getColorHexForCategory(item.name))
            }
            val categoryColor = if (item.name == CountdownCategories.ALL) {
                rawCategoryColor
            } else {
                rawCategoryColor.readableOnSurface()
            }

            val icon = if (item.name == CountdownCategories.ALL) {
                Icons.Default.AllInclusive
            } else {
                CountdownCategories.getIconForCategory(item.name)
            }

            val pillShape = RoundedCornerShape(pillCorner)
            val unselectedBg = if (isLight) {
                MaterialTheme.colorScheme.surface
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            }
            val unselectedBorder = MaterialTheme.colorScheme.outline.copy(
                alpha = if (isLight) 0.55f else 0.35f
            )

            Row(
                modifier = Modifier
                    .height(pillHeight)
                    .clip(pillShape)
                    .background(
                        if (isSelected) categoryColor.copy(alpha = if (isLight) 0.16f else 0.22f)
                        else unselectedBg
                    )
                    .border(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) categoryColor else unselectedBorder,
                        shape = pillShape
                    )
                    .clickable { onCategorySelected(item.name) }
                    .padding(horizontal = pillInnerPadding)
                    .testTag("category_chip_${item.name.lowercase()}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(iconSize),
                    tint = if (isSelected) categoryColor else MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        fontSize = labelFontSize
                    ),
                    color = if (isSelected) categoryColor else MaterialTheme.colorScheme.onSurface
                )

                // Distinct Category Counter Badge
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            if (isSelected) categoryColor
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                        .padding(horizontal = if (compact) 8.dp else 10.dp, vertical = if (compact) 2.dp else 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = item.count.toString(),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = if (compact) 12.sp else 13.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // If selected and editable, show quick edit pencil
                if (isSelected && item.name != CountdownCategories.ALL && onEditSelectedCategory != null) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onEditSelectedCategory(item.name) }
                            .padding(4.dp)
                            .testTag("button_edit_selected_category_${item.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit Category",
                            tint = categoryColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        if (onManageCategoriesClick != null) {
            item(key = "manage_categories_button") {
                val pillShape = RoundedCornerShape(pillCorner)
                Row(
                    modifier = Modifier
                        .height(pillHeight)
                        .clip(pillShape)
                        .background(
                            if (isLight) MaterialTheme.colorScheme.surface
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        )
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = if (isLight) 0.55f else 0.35f),
                            shape = pillShape
                        )
                        .clickable { onManageCategoriesClick() }
                        .padding(horizontal = pillInnerPadding)
                        .testTag("category_chip_manage"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = "Manage",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(iconSize)
                    )
                    Text(
                        text = "Manage",
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = labelFontSize
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (onAddCategoryClick != null) {
            item(key = "add_category_button") {
                val pillShape = RoundedCornerShape(pillCorner)
                Row(
                    modifier = Modifier
                        .height(pillHeight)
                        .clip(pillShape)
                        .background(
                            if (isLight) MaterialTheme.colorScheme.surface
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        )
                        .border(
                            width = 1.5.dp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = if (isLight) 0.75f else 0.6f),
                            shape = pillShape
                        )
                        .clickable { onAddCategoryClick() }
                        .padding(horizontal = pillInnerPadding)
                        .testTag("category_chip_add_new"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add Category",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(iconSize)
                    )
                    Text(
                        text = "New Category",
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = labelFontSize
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
