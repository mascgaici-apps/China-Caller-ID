# Third-party data notices

## Mainland China phone-prefix data

- Project: [jieeit/phone](https://github.com/jieeit/phone)
- License: MIT
- Source revision pinned by the build script: `62ad757490c8cd71d7456101bf7ea2629ca62f13`
- Upstream describes a 2026-10-22 dataset with 522,410 prefix records.
- CI downloads the upstream `src/data/phone.dat` and converts it into the app's bundled CSV asset.
- Prefix data is approximate. Mobile number portability means the originally assigned operator may differ from the caller's current operator. This is not identity or subscriber verification.

### Upstream MIT License

Copyright (c) 2026 Jieeit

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

## China fixed-line telephone area-code directory

- Project: [uiwjs/province-city-china](https://github.com/uiwjs/province-city-china)
- Source file: `packages/core/dist/district-code.json`
- Data bundled as `app/src/main/assets/landline_area_codes.csv` (329 distinct area codes; duplicate codes are grouped into a single city label).
- License: MIT
- Copyright (c) 2019 wabg

The directory identifies the geographic area associated with a public telephone area code. It does not identify the subscriber or establish that a call is legitimate.

### Upstream MIT License

MIT License

Copyright (c) 2019 wabg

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


## Exact customer-service hotline seed directory

The app includes a small hand-curated offline list of exact public customer-service short codes. The list is not a scraped or crowd-sourced spam database.

- China Mobile 10086, China Unicom 10010, China Telecom 10000: MIIT-affiliated government service guidance, https://tjca.miit.gov.cn/bsfw/bszn/art/2026/art_4cdc69ee883e409990033d44b49e0fab.html
- China Broadcasting Network 10099: MIIT-affiliated government service guidance, https://ynca.miit.gov.cn/bsfw/bszn/art/2026/art_692b2bbf49ea4a93bb7e7a9c313ab351.html
- SF Express 95338, JD Logistics 950616, EMS 11183, China Post 11185, ZTO 95311, YTO 95554, STO 95543, Yunda 95546, Deppon 95353: Shanghai Municipal Government delivery-service guide, https://english.shanghai.gov.cn/en-Individuals-DailyLife-HomeServices/20260813/cbbbbc32668144818eb7b4a6cf39716c.html
- J&T 956025 and Cainiao Express 956160: Sichuan Postal Administration public hotline notice, https://sc.spb.gov.cn/scsyzglj/c100057/c100058/202607/184f732084e34f87b1d5d3e4d8be4246.shtml

The source names, exact hotline numbers, and verification date are embedded with each record in CallerIdentityDirectory.kt. These public-service references are factual contact data; they are not a third-party software package or a spam-risk dataset. Re-verify each source before extending or refreshing the seed list.
