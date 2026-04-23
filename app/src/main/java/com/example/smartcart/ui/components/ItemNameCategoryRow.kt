package com.example.smartcart.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.smartcart.R
import com.example.smartcart.data.StoreCategory

@Composable
fun ItemNameCategoryRow(
    name: String,
    onNameChange: (String) -> Unit,
    category: StoreCategory?,
    onCategoryChange: (StoreCategory) -> Unit,
    modifier: Modifier = Modifier,
    nameLabel: String = stringResource(R.string.item_name),
    nameModifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            label = { Text(nameLabel) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            modifier = Modifier
                .fillMaxWidth()
                .then(nameModifier),
        )
        CategoryDropdown(
            selected = category,
            onSelected = onCategoryChange,
            label = stringResource(R.string.category),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
        )
    }
}
