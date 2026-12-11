package com.personal.dictionary.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personal.dictionary.model.LookupMode
import com.personal.dictionary.ui.theme.FlosimBarDark
import com.personal.dictionary.ui.theme.FlosimInputBorderDark
import com.personal.dictionary.ui.theme.FlosimThesaurusBlue

// Requested bottom navigation order: Home, Search, Games, Saved, Settings
enum class FlosimNavTab {
    HOME,
    SEARCH,
    GAMES,
    SAVED,
    SETTINGS,
}

/**
 * Tactile spring press-scale clickable modifier for responsive editorial UI feedback.
 */
fun Modifier.springClickable(
    scaleDown: Float = 0.94f,
    onClick: () -> Unit,
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) scaleDown else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh,
        ),
        label = "spring_press_scale",
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick,
        )
}

/**
 * Top bar modeled directly after dictionary.flosim.net:
 * Left: "DICTIONARY" button on dark charcoal strip
 * Right: Solid blue "T Thesaurus" button
 */
@Composable
fun FlosimTopBar(
    lookupMode: LookupMode,
    onSelectMode: (LookupMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dictTextColor by animateColorAsState(
        targetValue = if (lookupMode == LookupMode.DICTIONARY) Color.White else Color(0xFF9EA4AE),
        animationSpec = tween(220),
        label = "dict_label_color",
    )
    val dictUnderlineWidth by animateDpAsState(
        targetValue = if (lookupMode == LookupMode.DICTIONARY) 46.dp else 0.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "dict_underline_width",
    )
    val thesaurusBg by animateColorAsState(
        targetValue = if (lookupMode == LookupMode.THESAURUS) FlosimThesaurusBlue else FlosimThesaurusBlue.copy(alpha = 0.80f),
        animationSpec = tween(220),
        label = "thesaurus_bg",
    )
    val thesaurusUnderlineWidth by animateDpAsState(
        targetValue = if (lookupMode == LookupMode.THESAURUS) 56.dp else 0.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "thesaurus_underline_width",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(FlosimBarDark)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left: DICTIONARY button
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable { onSelectMode(LookupMode.DICTIONARY) }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Column(verticalArrangement = Arrangement.Center) {
                    Text(
                        text = "DICTIONARY",
                        color = dictTextColor,
                        fontSize = 16.sp,
                        fontWeight = if (lookupMode == LookupMode.DICTIONARY) FontWeight.SemiBold else FontWeight.Normal,
                        letterSpacing = 1.sp,
                    )
                    Spacer(Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .width(dictUnderlineWidth)
                            .height(2.dp)
                            .background(Color.White),
                    )
                }
            }

            // Right: Blue "T Thesaurus" button
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .background(thesaurusBg)
                    .clickable { onSelectMode(LookupMode.THESAURUS) }
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(2.dp),
                        color = Color.White.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.55f)),
                        modifier = Modifier.size(21.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "T",
                                color = Color.White,
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Thesaurus",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = if (lookupMode == LookupMode.THESAURUS) FontWeight.Bold else FontWeight.Medium,
                        )
                        Box(
                            modifier = Modifier
                                .width(thesaurusUnderlineWidth)
                                .height(2.dp)
                                .background(Color.White),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Crisp bordered single-line search field right under the top bar:
 * "enter a word to find"
 */
@Composable
fun FlosimSearchInputBar(
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
) {
    val isDark = MaterialTheme.colorScheme.background == Color.Black
    val borderColor by animateColorAsState(
        targetValue = if (query.isNotEmpty()) FlosimThesaurusBlue else if (isDark) FlosimInputBorderDark else MaterialTheme.colorScheme.outline,
        animationSpec = tween(180),
        label = "search_border_color",
    )
    val bgColor = if (isDark) Color.Black else MaterialTheme.colorScheme.surface
    val textColor = MaterialTheme.colorScheme.onBackground
    val hintColor = MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .height(46.dp)
            .background(bgColor, RoundedCornerShape(2.dp))
            .border(1.dp, borderColor, RoundedCornerShape(2.dp))
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (query.isEmpty()) {
                Text(
                    text = placeholder,
                    color = hintColor,
                    fontSize = 17.sp,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = textColor,
                    fontSize = 17.sp,
                    fontFamily = FontFamily.SansSerif,
                ),
                cursorBrush = SolidColor(FlosimThesaurusBlue),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier),
            )
        }
        if (query.isNotEmpty()) {
            IconButton(
                onClick = { onQueryChange("") },
                modifier = Modifier.size(30.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Clear",
                    tint = hintColor,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/**
 * 5-button bottom navigation bar in requested order:
 * [ Home ] [ Search ] [ Games ] [ Saved ] [ Settings ]
 */
@Composable
fun FlosimBottomBar(
    activeTab: FlosimNavTab,
    onSelectTab: (FlosimNavTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(FlosimBarDark)
            .navigationBarsPadding(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color(0xFF2B2B2B)),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // 1. Home
            FlosimNavItem(
                selected = activeTab == FlosimNavTab.HOME,
                label = "Home",
                onClick = { onSelectTab(FlosimNavTab.HOME) },
                modifier = Modifier.weight(1f),
            ) { tint ->
                Icon(
                    imageVector = Icons.Rounded.Home,
                    contentDescription = "Home",
                    tint = tint,
                    modifier = Modifier.size(25.dp),
                )
            }

            // 2. Search
            FlosimNavItem(
                selected = activeTab == FlosimNavTab.SEARCH,
                label = "Search",
                onClick = { onSelectTab(FlosimNavTab.SEARCH) },
                modifier = Modifier.weight(1f),
            ) { tint ->
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search",
                    tint = tint,
                    modifier = Modifier.size(25.dp),
                )
            }

            // 3. Word Games
            FlosimNavItem(
                selected = activeTab == FlosimNavTab.GAMES,
                label = "Games",
                onClick = { onSelectTab(FlosimNavTab.GAMES) },
                modifier = Modifier.weight(1f),
            ) { tint ->
                Icon(
                    imageVector = Icons.Rounded.SportsEsports,
                    contentDescription = "Word Games",
                    tint = tint,
                    modifier = Modifier.size(26.dp),
                )
            }

            // 4. Saved (Bookmark ribbon with star)
            FlosimNavItem(
                selected = activeTab == FlosimNavTab.SAVED,
                label = "Saved",
                onClick = { onSelectTab(FlosimNavTab.SAVED) },
                modifier = Modifier.weight(1f),
            ) { tint ->
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Bookmark,
                        contentDescription = "Saved",
                        tint = tint,
                        modifier = Modifier.size(26.dp),
                    )
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = FlosimBarDark,
                        modifier = Modifier
                            .size(12.dp)
                            .padding(bottom = 2.dp),
                    )
                }
            }

            // 5. Settings
            FlosimNavItem(
                selected = activeTab == FlosimNavTab.SETTINGS,
                label = "Settings",
                onClick = { onSelectTab(FlosimNavTab.SETTINGS) },
                modifier = Modifier.weight(1f),
            ) { tint ->
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Settings",
                    tint = tint,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

@Composable
private fun FlosimNavItem(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconContent: @Composable (tint: Color) -> Unit,
) {
    val tint by animateColorAsState(
        targetValue = if (selected) Color.White else Color(0xFF8E939C),
        animationSpec = tween(200),
        label = "nav_tint",
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.12f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "nav_icon_scale",
    )
    val barWidth by animateDpAsState(
        targetValue = if (selected) 26.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "nav_bar_width",
    )

    Column(
        modifier = modifier
            .fillMaxHeight()
            .springClickable(scaleDown = 0.90f, onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier.graphicsLayer {
                scaleX = iconScale
                scaleY = iconScale
            },
        ) {
            iconContent(tint)
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
        Spacer(Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .width(barWidth)
                .height(2.dp)
                .background(FlosimThesaurusBlue),
        )
    }
}

/**
 * Crisp 3dp rectangular segmented selector matching Wordbench's Listen / Slow controls.
 */
@Composable
fun FlosimSegmentedBar(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val borderColor = MaterialTheme.colorScheme.outlineVariant
    val inactiveBg = MaterialTheme.colorScheme.surfaceContainerLow
    val inactiveText = MaterialTheme.colorScheme.onBackground

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
            .border(1.dp, borderColor, RoundedCornerShape(3.dp))
            .background(inactiveBg, RoundedCornerShape(3.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            val segBg by animateColorAsState(
                targetValue = if (selected) FlosimThesaurusBlue else Color.Transparent,
                animationSpec = tween(180),
                label = "seg_bg_$idx",
            )
            val segFg by animateColorAsState(
                targetValue = if (selected) Color.White else inactiveText.copy(alpha = 0.82f),
                animationSpec = tween(180),
                label = "seg_fg_$idx",
            )
            if (idx > 0) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(borderColor),
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(segBg)
                    .clickable { onSelect(idx) }
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    color = segFg,
                    fontSize = 14.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Crisp 3dp rectangular filter chip matching Wordbench's geometric aesthetic.
 */
@Composable
fun FlosimRectChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg by animateColorAsState(
        targetValue = if (selected) FlosimThesaurusBlue else MaterialTheme.colorScheme.surfaceContainerLow,
        animationSpec = tween(160),
        label = "rect_chip_bg",
    )
    val fg by animateColorAsState(
        targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f),
        animationSpec = tween(160),
        label = "rect_chip_fg",
    )
    val border = if (selected) FlosimThesaurusBlue else MaterialTheme.colorScheme.outlineVariant

    Box(
        modifier = modifier
            .height(34.dp)
            .background(bg, RoundedCornerShape(3.dp))
            .border(1.dp, border, RoundedCornerShape(3.dp))
            .springClickable(scaleDown = 0.95f, onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = fg,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
        )
    }
}
