package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CountryEntry
import com.example.data.local.WorldCountriesDirectory
import com.example.domain.model.CityOption
import com.example.ui.components.EmeraldCircleIcon
import com.example.ui.components.EmeraldGradientButton
import com.example.ui.theme.CardGradientStart
import com.example.ui.theme.EmeraldBorderBase
import com.example.ui.theme.EmeraldBorderSoft
import com.example.ui.theme.TextPrimaryWhite
import com.example.ui.theme.TextSecondaryMint

@Composable
fun LocationPickerSheet(
    isFetchingGps: Boolean,
    onUseGps: () -> Unit,
    onPickRegion: (CityOption) -> Unit
) {
    var selectedCountry by remember { mutableStateOf<CountryEntry?>(null) }
    var countryQuery by remember { mutableStateOf("") }
    var regionQuery by remember { mutableStateOf("") }

    val filteredCountries = remember(countryQuery) {
        WorldCountriesDirectory.searchCountries(countryQuery)
    }
    val filteredRegions = remember(selectedCountry, regionQuery) {
        selectedCountry?.let { WorldCountriesDirectory.searchRegions(it, regionQuery) }.orEmpty()
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = TextPrimaryWhite,
        unfocusedTextColor = TextPrimaryWhite,
        focusedBorderColor = EmeraldBorderBase,
        unfocusedBorderColor = EmeraldBorderSoft,
        focusedPlaceholderColor = TextSecondaryMint,
        unfocusedPlaceholderColor = TextSecondaryMint,
        cursorColor = TextPrimaryWhite,
        focusedContainerColor = CardGradientStart.copy(alpha = 0.35f),
        unfocusedContainerColor = CardGradientStart.copy(alpha = 0.25f)
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectedCountry != null) {
                IconButton(
                    onClick = {
                        selectedCountry = null
                        regionQuery = ""
                    },
                    modifier = Modifier.testTag("location_picker_back_country")
                ) {
                    EmeraldCircleIcon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.change_country),
                        circleSize = 36.dp,
                        iconSize = 20.dp
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (selectedCountry == null) {
                        stringResource(R.string.select_country_title)
                    } else {
                        stringResource(R.string.select_region_title)
                    },
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimaryWhite
                )
                selectedCountry?.let { country ->
                    Text(
                        text = country.nameArabic,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondaryMint
                    )
                }
            }
        }

        EmeraldGradientButton(
            onClick = onUseGps,
            enabled = !isFetchingGps,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("location_picker_gps_button")
        ) {
            EmeraldCircleIcon(
                imageVector = Icons.Outlined.MyLocation,
                contentDescription = null,
                circleSize = 30.dp,
                iconSize = 18.dp
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.enable_location),
                color = TextPrimaryWhite,
                fontWeight = FontWeight.Bold
            )
        }

        if (selectedCountry == null) {
            OutlinedTextField(
                value = countryQuery,
                onValueChange = { countryQuery = it },
                placeholder = { Text(stringResource(R.string.search_country_hint)) },
                leadingIcon = {
                    EmeraldCircleIcon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        circleSize = 32.dp,
                        iconSize = 18.dp
                    )
                },
                colors = fieldColors,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("country_search_input")
            )
            if (filteredCountries.isEmpty()) {
                Text(
                    text = stringResource(R.string.no_cities_found),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondaryMint,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.height(360.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(filteredCountries, key = { it.code }) { country ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    if (country.regions.size == 1) {
                                        onPickRegion(country.regions.first())
                                    } else {
                                        selectedCountry = country
                                        regionQuery = ""
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 12.dp)
                                .testTag("country_item_${country.code}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            EmeraldCircleIcon(
                                imageVector = Icons.Outlined.Public,
                                contentDescription = null,
                                circleSize = 34.dp,
                                iconSize = 18.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = country.nameArabic,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimaryWhite
                                )
                                if (country.regions.size > 1) {
                                    Text(
                                        text = "${country.regions.size} محافظة / مدينة",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondaryMint
                                    )
                                }
                            }
                            EmeraldCircleIcon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                circleSize = 30.dp,
                                iconSize = 18.dp
                            )
                        }
                        HorizontalDivider(color = EmeraldBorderSoft.copy(alpha = 0.45f))
                    }
                }
            }
        } else {
            val country = selectedCountry!!
            OutlinedButton(
                onClick = {
                    selectedCountry = null
                    regionQuery = ""
                },
                colors = emeraldOutlinedButtonColors(),
                border = emeraldOutlinedButtonBorder(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.change_country), color = TextPrimaryWhite)
            }
            OutlinedTextField(
                value = regionQuery,
                onValueChange = { regionQuery = it },
                placeholder = { Text(stringResource(R.string.search_region_hint)) },
                leadingIcon = {
                    EmeraldCircleIcon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        circleSize = 32.dp,
                        iconSize = 18.dp
                    )
                },
                colors = fieldColors,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("region_search_input")
            )
            LazyColumn(
                modifier = Modifier.height(320.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items(filteredRegions, key = { "${it.countryCode}_${it.cityName}" }) { region ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onPickRegion(region) }
                            .padding(horizontal = 10.dp, vertical = 14.dp)
                            .testTag("region_item_${region.cityName}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EmeraldCircleIcon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            circleSize = 34.dp,
                            iconSize = 18.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = region.cityName,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimaryWhite
                            )
                            Text(
                                text = "${region.countryName} • ${region.timeZoneId}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondaryMint
                            )
                        }
                        EmeraldCircleIcon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            circleSize = 30.dp,
                            iconSize = 18.dp
                        )
                    }
                    HorizontalDivider(color = EmeraldBorderSoft.copy(alpha = 0.45f))
                }
            }
        }
    }
}
