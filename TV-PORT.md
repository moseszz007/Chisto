# Canta — Android TV port plan

Goal: the app must be fully usable with a TV remote (D-pad + OK + BACK) on a
landscape screen, without a touchscreen.

Already done, do not redo:

- The TV manifest bits now live in the `tv` flavor overlay
  (`androidApp/src/tv/AndroidManifest.xml`): `android.software.leanback`,
  `android.hardware.touchscreen` not required, `LEANBACK_LAUNCHER` and the TV
  banner. The `phone` flavor keeps the plain `LAUNCHER` manifest.
- Leanback library is NOT needed: Compose supports D-pad natively.

Missing: visible focus, initial focus, selection without a touchscreen.

IMPORTANT: every `oldString` and `newString` below is exact. Copy it character
for character, including all spaces. Do not reformat, do not re-indent.
Do not rewrite whole files. Use one `edit` call per block.

---

## STEP 1 — Focus highlight + long-press selection in `AppTile.kt`

File: `Canta/composeApp/src/commonMain/kotlin/io/github/samolego/canta/ui/component/AppTile.kt`

### 1.1 imports

oldString:

```
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
```

newString:

```
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
```

### 1.2 imports

oldString:

```
import androidx.compose.runtime.Composable
```

newString:

```
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
```

### 1.3 imports

oldString:

```
import androidx.compose.ui.Modifier
```

newString:

```
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
```

### 1.4 opt-in

oldString:

```
@OptIn(ExperimentalLayoutApi::class)
```

newString:

```
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
```

### 1.5 focused state

oldString:

```
) {
    Card(
        modifier = modifier,
```

newString:

```
) {
    var isFocused by remember { mutableStateOf(false) }

    Card(
        modifier = modifier,
```

### 1.6 border

oldString:

```
        border =
                if (showBorder) {
                    BorderStroke(2.dp, checkedColor)
                } else null
```

newString:

```
        border = when {
            isFocused -> BorderStroke(3.dp, MaterialTheme.colorScheme.primary)
            showBorder -> BorderStroke(2.dp, checkedColor)
            else -> null
        }
```

### 1.7 background

oldString:

```
                        containerColor =
                                if (isSelected) {
                                    checkedBackgroundColor
                                } else {
```

newString:

```
                        containerColor =
                                if (isFocused) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                } else if (isSelected) {
                                    checkedBackgroundColor
                                } else {
```

### 1.8 click and long-press

oldString:

```
                    Modifier.clickable(
                        onClick = onShowDialog,
                    ),
```

newString:

```
                    Modifier
                        .onFocusChanged { isFocused = it.isFocused }
                        .combinedClickable(
                            onClick = onShowDialog,
                            onLongClick = { onCheckChanged(!isSelected) },
                        ),
```

### 1.9 checkbox must not take focus

oldString:

```
                Checkbox(
                    checked = isSelected,
```

newString:

```
                Checkbox(
                    modifier = Modifier.focusProperties { canFocus = false },
                    checked = isSelected,
```

### 1.10 verify

Run and check that all three words appear:

```
Select-String -Path "Canta\composeApp\src\commonMain\kotlin\io\github\samolego\canta\ui\component\AppTile.kt" -Pattern "combinedClickable|onFocusChanged|focusProperties"
```

### 1.11 add long-press selection

oldString:

```
                            onClick = onShowDialog,
```

newString:

```
                            onClick = onShowDialog,
                            onLongClick = { onCheckChanged(!isSelected) },
```

---

## STEP 2 — Initial focus in `AppList.kt`

File: `Canta/composeApp/src/commonMain/kotlin/io/github/samolego/canta/ui/component/AppList.kt`

### 2.1 imports

oldString:

```
import androidx.compose.foundation.lazy.grid.items
```

newString:

```
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
```

### 2.2 imports

oldString:

```
import androidx.compose.runtime.Composable
```

newString:

```
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
```

### 2.3 imports

oldString:

```
import androidx.compose.ui.Modifier
```

newString:

```
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
```

### 2.4 focus requester

oldString:

```
    val allowUnsafeUninstalls by settingsViewModel.allowUnsafeUninstalls.collectAsStateWithLifecycle()
```

newString:

```
    val allowUnsafeUninstalls by settingsViewModel.allowUnsafeUninstalls.collectAsStateWithLifecycle()

    val firstTileFocus = remember { FocusRequester() }
    LaunchedEffect(appList) {
        if (appList.isNotEmpty()) {
            runCatching { firstTileFocus.requestFocus() }
        }
    }
```

### 2.5 indexed items

oldString:

```
                    items(appList, key = { it.packageName }) { appInfo ->
```

newString:

```
                    itemsIndexed(appList, key = { _, app -> app.packageName }) { index, appInfo ->
```

### 2.6 first tile focus

oldString:

```
                            modifier = Modifier.padding(vertical = 2.dp),
```

newString:

```
                            modifier = Modifier
                                .padding(vertical = 2.dp)
                                .then(
                                    if (index == 0) Modifier.focusRequester(firstTileFocus) else Modifier
                                ),
```

### 2.7 verify

```
Select-String -Path "Canta\composeApp\src\commonMain\kotlin\io\github\samolego\canta\ui\component\AppList.kt" -Pattern "itemsIndexed|firstTileFocus"
```

---

## STEP 3 — Focus ring for top bar buttons in `IconClickButton.kt`

File: `Canta/composeApp/src/commonMain/kotlin/io/github/samolego/canta/ui/component/IconClickButton.kt`

### 3.1 imports

oldString:

```
import androidx.compose.foundation.layout.size
```

newString:

```
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
```

### 3.2 imports

oldString:

```
import androidx.compose.material3.Icon
```

newString:

```
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
```

### 3.3 imports

oldString:

```
import androidx.compose.runtime.Composable
```

newString:

```
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
```

### 3.4 imports

oldString:

```
import androidx.compose.ui.Modifier
```

newString:

```
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
```

### 3.5 focused state and ring

oldString:

```
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.size((48 * scale).dp),
    ) {
```

newString:

```
) {
    var focused by remember { mutableStateOf(false) }
    IconButton(
        onClick = onClick,
        modifier = modifier
            .size((48 * scale).dp)
            .onFocusChanged { focused = it.isFocused }
            .background(
                color = if (focused) MaterialTheme.colorScheme.primary.copy(alpha = 0.3f) else Color.Transparent,
                shape = CircleShape,
            ),
    ) {
```

---

## STEP 4 — TV banner

### 4.1 create the banner drawable

Create `Canta/androidApp/src/main/res/drawable/tv_banner.xml` with exactly:

```xml
<?xml version="1.0" encoding="utf-8"?>
<layer-list xmlns:android="http://schemas.android.com/apk/res/android">
    <item>
        <shape android:shape="rectangle">
            <solid android:color="#1B5E20" />
        </shape>
    </item>
    <item
        android:width="96dp"
        android:height="96dp"
        android:gravity="center"
        android:drawable="@mipmap/ic_launcher_foreground" />
</layer-list>
```

### 4.2 use it in the manifest

The banner is already wired in the TV flavor overlay
(`androidApp/src/tv/AndroidManifest.xml`, `android:banner="@drawable/tv_banner"`).
The phone flavor doesn't use it.

---

## STEP 5 — Final verification

Run:

```
Select-String -Path "Canta\composeApp\src\commonMain\kotlin\io\github\samolego\canta\ui\component\AppTile.kt" -Pattern "combinedClickable|onFocusChanged|focusProperties"
Select-String -Path "Canta\composeApp\src\commonMain\kotlin\io\github\samolego\canta\ui\component\AppList.kt" -Pattern "itemsIndexed|firstTileFocus"
Select-String -Path "Canta\androidApp\src\main\AndroidManifest.xml" -Pattern "banner"
```

All patterns must be found. If not, fix the file and check again.
