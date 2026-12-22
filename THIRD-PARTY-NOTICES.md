# Third-party notices

## ChistyTV

The TV clean-up profiles bundled in `composeApp/src/commonMain/composeResources/files/tv-profiles.json` and the platform package database in `composeApp/src/commonMain/composeResources/files/chistytv-packages.json` are derived from the **ChistyTV** project:

- https://github.com/by-sonic/chistytv (platform package lists)

ChistyTV is based on the CleanYourTV community lists:

- https://github.com/Gathin23/cleanyourtv (community TV lists and launcher)

Both are published under the MIT licence:

```
MIT License

Copyright (c) ChistyTV / Clean Your TV contributors

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```

Canta only reads this data. It does not include or replace the ChistyTV
application or the Clean Your TV launcher.

## TVCleanzer package database

The expanded TV clean-up database bundled in
`composeApp/src/commonMain/composeResources/files/chistytv-packages.json`
merges the ChistyTV rules above with the package database from **TVCleanzer**:

- https://github.com/Meteoric-Potential-Unipessoal-Lda/tvcleanzer (`assets/packages.json`)

TVCleanzer's package database is published under the MIT licence (see its
`NOTICE.md`): it is built from the tested per-model lists in CleanYourTV and
contains Russian labels, explanations and removal counts for the packages.
Only the data (labels, explanations and package verdicts) is used; TVCleanzer's
source code is not included.

```
MIT License

Copyright (c) 2026 Gathin

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```

## Fonts

The app bundles the **Inter** and **Syne** font families in
`composeApp/src/commonMain/composeResources/font/`. Both are published under
the SIL Open Font License 1.1:

- Inter — Copyright 2020 The Inter Project Authors (https://github.com/rsms/inter) — full text in `licenses/OFL-Inter.txt`
- Syne — Copyright 2017 The Syne Project Authors (https://gitlab.com/bonjour-monde/fonderie/syne-typeface) — full text in `licenses/OFL-Syne.txt`

The font files were taken from the TVCleanzer repository (`assets/fonts`),
where they are distributed under the same OFL licence. The design of Chisto's
midnight-teal theme is original Compose code inspired by TVCleanzer's look;
no TVCleanzer source code or image assets are copied.
