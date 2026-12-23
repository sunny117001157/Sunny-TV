# 阳光TV 手机端界面交付报告

> 范围：`app/src/main/java/com/github/tvbox/osc/ui/mobile/**` + `res/**/m_*.xml` + `AndroidManifest.xml` 中追加的 Activity。
> 未编译（无 JDK / SDK），以下“待重点检查”列出所有拿不准的调用点。

## 0. 两个必须先知道的前提

1. **工程里原本没有 `ui/activity/PlayActivity`**（全工程只有 `LivePlayActivity` / `PlayFragment`，Manifest 也没有该条目）。
   已向主会话确认：主会话不新增 `PlayActivity`，手机端使用新增的 `MobilePlayActivity`
   （薄容器，横屏全屏，托管同一个 `PlayFragment`，不写任何播放逻辑）。
2. **`MobilePlayActivity` 继承 `com.github.tvbox.osc.base.BaseActivity`**（主会话批准的例外）：
   `PlayFragment extends BaseLazyFragment implements CustomAdapt`，其 `onCreateView/onResume` 会按宿主 Activity 的
   `CustomAdapt` 做 AutoSize 换算（1280 设计稿），宿主不是 `CustomAdapt` 时 `getSizeInDp()` 返回 0。
   Manifest 中它是 `sensorLandscape` + `@style/AppTheme.NoActionBar` + `exported=false`。

## 1. 新增 / 修改的文件清单

### 1.1 新增 Java（`app/src/main/java/com/github/tvbox/osc/ui/mobile/`）

| 文件 | 说明 |
| --- | --- |
| `MobileBaseActivity.java` | 手机端公共基类（继承 `AppCompatActivity`，不实现 `CustomAdapt`） |
| `MobileUtils.java` | dp 换算、网格列数、HTML 文案清洗、Glide 封面加载 |
| `MobileBottomSheet.java` | 底部弹窗（`BottomSheetDialog` + 单选列表） |
| `MobileVideoAdapter.java` | 视频网格（首页 / 分类 / 搜索结果） |
| `MobileTabAdapter.java` | 横向分类标签 |
| `MobileChipAdapter.java` | 搜索历史 / 筛选取值小标签 |
| `MobileFlagAdapter.java` | 详情页线路标签 |
| `MobileSeriesAdapter.java` | 详情页选集网格 |
| `MobileSheetAdapter.java` | 底部弹窗单选项 |
| `MobileRecordAdapter.java` | 历史 / 收藏列表 |
| `MobileRowAdapter.java` | 设置 / 我的的通用行（分组标题 / 普通行 / 输入行） |
| `MobileSearchActivity.java` | 搜索页 |
| `MobileDetailActivity.java` | 详情页 |
| `MobileMineActivity.java` | 我的 |
| `MobileRecordActivity.java` | 历史 / 收藏公共实现（抽象类） |
| `MobileHistoryActivity.java` | 观看历史 |
| `MobileCollectActivity.java` | 我的收藏 |
| `MobileSettingsActivity.java` | 接口设置 |
| `MobilePlayerLauncher.java` | 播放启动入口（唯一入口） |
| `MobilePlayActivity.java` | 全屏播放器容器（继承 `BaseActivity`） |

### 1.2 修改的 Java

- `app/src/main/java/com/github/tvbox/osc/ui/mobile/MobileHomeActivity.java`：占位实现整体替换为正式首页。

### 1.3 新增资源

- `app/src/main/res/values/m_colors.xml`、`m_dimens.xml`、`m_strings.xml`（简体中文）、`m_styles.xml`（`MobileTheme`）
- `app/src/main/res/drawable/m_bg_*.xml`（10 个形状）、`m_ic_*.xml`（13 个矢量图标）
- `app/src/main/res/layout/m_activity_{home,search,detail,mine,record,settings,play}.xml`
- `app/src/main/res/layout/m_item_{video,tab,chip,flag,series,record,nav,row,row_header,row_input,sheet_option}.xml`
- `app/src/main/res/layout/m_sheet_list.xml`、`m_sheet_filter.xml`、`m_view_state.xml`（加载中 / 空 / 出错三态）

### 1.4 修改的现有文件

- `app/src/main/AndroidManifest.xml`
  - 追加 7 个 Activity：`MobileSearchActivity`、`MobileDetailActivity`、`MobileMineActivity`、`MobileHistoryActivity`、
    `MobileCollectActivity`、`MobileSettingsActivity`（均 `portrait` + `exported=false` + `@style/MobileTheme`）、
    `MobilePlayActivity`（`sensorLandscape` + `@style/AppTheme.NoActionBar` + `exported=false`）。
  - **对已有条目做了一处必要修改**：占位条目 `.ui.mobile.MobileHomeActivity` 原本只有 `android:exported="false"`，
    补上了 `android:screenOrientation="portrait"` 和 `android:theme="@style/MobileTheme"`。
    原因：应用级主题 `AppTheme.NoActionBar` 带 `windowFullscreen=true`，不覆盖的话首页会没有状态栏且不锁竖屏；
    `setTheme()` 在 `onCreate` 里调用已经太晚（窗口已创建）。这是唯一被改动的已有条目，其余条目未动。
- `docs/mobile-ui-report.md`（本文件，新建）

没有修改其他任何现有文件。

## 2. 各界面职责与关键交互

### `MobileBaseActivity`
- 深色主题（状态栏 `sun_bg`、浅色文字）、`AppManager` 注册 / 注销、`toast()`、`setupBack()`、`restartToSplash()`。
- 统一状态视图：`setupStateView()` / `showLoading()` / `showContent()` / `showEmpty(msg, sub, 动作1, 动作2)` / `showError(msg, 重试)`。
- **AutoSize 处理（重点）**：工程全局启用了 AutoSize（设计稿 1280×720、mm 单位）。它会给所有非 `CustomAdapt` 的 Activity
  自动套全局缩放，手机竖屏下 dp 会被放大约一倍。基类重写 `getResources()`，每次取资源时把 `DisplayMetrics` 的
  `density / scaledDensity / densityDpi` 还原为设备真实密度（`Display.getRealMetrics`，兜底 `Resources.getSystem()`），
  并在 `onStart/onResume` 再校正一次。基类本身**不调用任何 AutoSize API**。若 AutoSize 实际没有对非 CustomAdapt
  Activity 生效，这段是空操作，不影响结果。

### `MobileHomeActivity`（首页）
- 启动：`new ConfigLoader().load(false, this, callback)`；`onReady` → `sourceViewModel.getSort(homeSourceBean.getKey())`。
- 顶栏：logo + “阳光TV” + 当前站点名（点击弹底部弹窗，列表来自 `ApiConfig.get().getSwitchSourceBeanList()`，
  选中后 `setSourceBean(bean)` + `SourceViewModel.clearSortCache(key)` + 重新 `getSort`）+ 搜索图标。
- 分类标签：`DefaultConfig.adjustSort(key, sortList, false)` 的结果，前面加一个“推荐”。
- “推荐”：`AbsSortXml.videoList`；为空时显示提示 + 重试。
- 分类页：3 列网格（`screenWidthDp ≥ 600` 为 4 列，`≥ 840` 为 5 列），滚到底自动加载下一页
  （`pagecount > 0 && page > pagecount` 或空页时停止；`pagecount == 0` 时一直翻到空页）。
  同一时间只允许一个列表请求在途：切换分类 / 筛选时若上一个请求还没回来，标记为过期，回来后丢弃并重新请求当前分类。
- 筛选：分类带 `filters` 时显示筛选入口，底部弹窗里每个筛选项一行横向标签，选择后写入 `sortData.filterSelect` 并刷新。
- 下拉刷新（`SwipeRefreshLayout`）、`folder` / `cover` 条目进入子目录（返回键退回上一级）、`action` 条目走 `sourceViewModel.action()`。
- 底部导航 4 项：首页（回顶）/ 搜索 / 直播（`LivePlayActivity`）/ 我的。
- 状态：无接口（logo + “还没有配置接口” + “添加接口” → `MobileSettingsActivity`）、出错（提示 + 重试）、空分类、空站点。
- 点击视频 → `MobileDetailActivity`（extras：`id`、`sourceKey`、`title`、`picture`）；`msearch:` 条目 → 搜索页。

### `MobileSearchActivity`
- 搜索框（回车 / 按钮）+ 搜索历史（`HawkConfig.SEARCH_HISTORY`，`HistoryHelper.setSearchHistory / clearSearchHistory`）。
- 聚合搜索：`ApiConfig.get().getSearchSourceBeanList()`（异常时回退 `getSourceBeanList()`），首页站点排第一，
  过滤 `isSearchable()` 与 `SearchHelper.getSourcesForSearch()`，6 线程池逐站调用
  `sourceViewModel.getSearch(siteKey, wd, token)`（type=3 爬虫是同步调用，必须在工作线程）。
- 结果通道：**EventBus `RefreshEvent.TYPE_SEARCH_RESULT`**（与 `SearchActivity` / `FastSearchActivity` 一致；`searchResult` LiveData 不投递搜索结果）。
  按 `searchToken` 校验、`sourceKey` 去重，逐站追加（`SearchHelper.sortSearchResults`），带站点名角标；状态栏显示进度。
- 25 秒总超时：未返回的站点直接放弃并结束搜索。
- `folder` 条目可进入目录（`sourceViewModel.getList(sourceKey, id)`，返回键逐级退回）。
- 点击结果 → `MobileDetailActivity`。

### `MobileDetailActivity`
- 接收 `id`、`sourceKey`、`title`、`picture`、`collect`；`sourceViewModel.getDetail(sourceKey, id)` 后观察 `detailResult`
  （按 `absXml.sourceKey` 过滤，兼容 `push_agent / push_fallback`）。
- 展示：海报、标题、年份 / 地区 / 类型 / 备注、导演 / 演员、来源、简介（3 行，点击展开 / 收起）、
  线路横向标签、选集网格、正序 / 倒序。
- 读取观看记录 `RoomDataManger.getVodInfo(sourceKey, vodId)` 恢复 `playIndex / playFlag / playerCfg / reverseSort`
  （与 `DetailActivity` 一致），播放按钮显示“继续播放 第X集”。
- 收藏：`RoomDataManger.isVodCollect / insertVodCollect / deleteVodCollect`（与 `DetailActivity` 一致）。
- 无剧集：显示“这个站点没有提供可播放的剧集”；详情为空 / 出错：重试 + “搜索其他来源”。
- 监听 `RefreshEvent.TYPE_REFRESH`：播放器切集（`Integer`）、播放器配置（`JSONObject`）、`VodInfo` 回传时同步选集并写历史。
- 生命周期：`onResume` 刷新“继续播放”按钮；`onDestroy` 取消 `detail` 请求。

### `MobileMineActivity`
- 入口：观看历史、我的收藏、接口设置、关于（版本号 + 简介 + “不内置任何内容源” + AGPL-3.0）。

### `MobileHistoryActivity` / `MobileCollectActivity`
- 历史：`RoomDataManger.getAllVodRecord(100)`，显示“上次看到 X”和来源；收藏：`RoomDataManger.getAllVodCollect()`。
- 点击 → 详情（收藏带 `collect=true`）；原站点不存在时用片名打开搜索。
- “删除”模式下点击条目删除（`deleteVodRecord(sourceKey, vodInfo)` / `deleteVodCollect(id)`）；“清空”二次确认
  （`deleteVodRecordAll()` / `deleteVodCollectAll()`）。监听 `TYPE_HISTORY_REFRESH` 自动刷新。

### `MobileSettingsActivity`
- 点播接口：输入框预填 `Hawk.get(HawkConfig.API_URL, "")` + 保存；接口历史（`API_HISTORY`）点击后填入输入框；
  `API_LINE_LIST` 有数据时显示“线路切换”。
- 保存接口：`HistoryHelper.setApiHistory(api)` → `Hawk.put(API_URL, api)` → 非线路地址时 `HistoryHelper.clearApiLineList()`
  → 直播地址为空或与旧点播地址相同时同步写入 `LIVE_API_URL` → `SourceViewModel.clearRuntimeCache()` → 回到 `SplashActivity`。
- 直播接口：`LIVE_API_URL` + `HistoryHelper.setLiveApiHistory`。
- 画面比例：`HawkConfig.PLAY_SCALE`（`PlayerHelper.getScaleName`）。
- 界面模式：自动 / 电视 / 手机（`DeviceMode.setMode`），切换后回到 `SplashActivity`（`CLEAR_TASK | NEW_TASK`）。
- 清除缓存：`ApiConfig.get().clearSpiderCache()` + `FileUtils.cleanDirectory(FileUtils.getCachePath())` + `FileUtils.clearSpiderCacheFiles()`，完成后重启。
- 关于：版本号、说明。

### `MobilePlayActivity`
- 布局只有一个全屏 `FrameLayout`（`m_activity_play.xml`）。
- `init()`：`add(R.id.m_play_container, new PlayFragment()).commitNowAllowingStateLoss()` + `setPreviewMode(false)`。
- `onPostResume()`（Fragment 已 RESUMED、视图已创建）：校验 `App.getInstance().getVodInfo()` 与 `sourceKey`，
  然后 `setPreviewMode(false)` → `setAutoSwitchLineEnabled(false)` → `setData(bundle)`。
- 返回键：先 `playFragment.onBackPressed()`，再 `setPlayTitle(false)` / `setExitingPreview(true)` 后 `finish()`。
- 转发 `dispatchKeyEvent / onKeyDown / onKeyUp` 给 `PlayFragment`。
- 暂停 / 恢复由 `PlayFragment` 自己的 `onPause / onResume` 处理（未调用 `pauseForHidden()`，那是 DetailActivity 退出预览时用的）。

## 3. 与现有代码的衔接点

### 启动播放（`MobilePlayerLauncher.play(activity, vodInfo, playSourceKey, recordSourceKey)`）
逐项对照 `DetailActivity.insertVod()`（约 1858 行）与 `jumpToPlay()`（约 637 行）：

| 步骤 | DetailActivity | 手机端 |
| --- | --- | --- |
| `playNote` | `vodInfo.playNote = 当前集名`（异常置空） | 相同 |
| 写历史 | `RoomDataManger.insertVodRecord(firstsourceKey, vodInfo)` | `insertVodRecord(recordSourceKey, vodInfo)`（默认与 `sourceKey` 相同） |
| 历史事件 | `EventBus.post(RefreshEvent.TYPE_HISTORY_REFRESH)` | 相同 |
| 交给播放器 | `App.getInstance().setVodInfo(vodInfo)` | 相同 |
| extras | `bundle.putString("sourceKey", sourceKey)` | 相同（`PlayFragment.setData()` 只读 `"sourceKey"`，`VodInfo` 从 `App.getInstance().getVodInfo()` 取） |
| 启动 | 内嵌 `PlayFragment.setData(bundle)` | `startActivity(MobilePlayActivity)`，`onPostResume` 时 `setData(bundle)` |

- 播放器内：`setPreviewMode(false)`、`setAutoSwitchLineEnabled(false)`（对应 DetailActivity 的全屏非预览状态）。
- `playerCfg`：详情页从观看记录恢复 `vodInfo.playerCfg`，播放器在切集 / 改配置时通过 `TYPE_REFRESH`（`JSONObject`）回传，详情页写回并保存历史。
- 进度键：`progressKey = mVodInfo.sourceKey + mVodInfo.id + mVodInfo.playFlag + mVodInfo.playIndex + 集名`，由 `PlayFragment.play()` 自己计算，
  手机端只需保证 `vodInfo.sourceKey / id / playFlag / playIndex` 正确（`vodInfo.sourceKey` 取 `video.sourceKey`，缺失时回退传入的 `sourceKey`）。
- 直播：`new Intent(this, LivePlayActivity.class)`，无 extras（`LivePlayActivity` 自己加载直播配置）。

### 收藏 / 历史
- 收藏：`isVodCollect(sourceKey, vodId)` / `insertVodCollect(sourceKey, vodInfo)` / `deleteVodCollect(sourceKey, vodInfo)` / `deleteVodCollect(id)` / `deleteVodCollectAll()`。
- 历史：`insertVodRecord`、`getVodInfo(sourceKey, vodId)`、`getAllVodRecord(100)`、`deleteVodRecord(sourceKey, vodInfo)`、`deleteVodRecordAll()`。
- 与电视端一样，数据库读写都在主线程。

## 4. 不确定能否编译通过 / 需要重点检查的调用点

按风险从高到低：

1. **主题**：`MobileTheme` 继承 `Theme.MaterialComponents.NoActionBar`（material 1.4.0），配合
   `com.google.android.material.bottomsheet.BottomSheetDialog(Context)` / `setContentView(View)` / `show()`。
   若该主题名不存在或与 `BottomSheetDialog` 不兼容，是最先会报错的地方（样式 / 运行时）。
2. **`MobilePlayActivity`**：继承 `BaseActivity`；`onPostResume()` 覆写；`PlayFragment` 的
   `setData(Bundle)`、`setPreviewMode(boolean)`、`setAutoSwitchLineEnabled(boolean)`、`onBackPressed()`、
   `setPlayTitle(boolean)`、`setExitingPreview(boolean)`、`dispatchKeyEvent(KeyEvent)`、`onKeyDown(int, KeyEvent)`、
   `onKeyUp(int, KeyEvent)`（均已 grep 确认为 public）。
3. **`MobileBaseActivity.getResources()` 覆写**（编译无风险，运行时需验证）：AutoSize 全局缩放是否被正确还原。
4. **`androidx.core.widget.NestedScrollView`**、**`androidx.core.widget.ImageViewCompat.setImageTintList(ImageView, ColorStateList)`**：
   依赖 appcompat 传递进来的 `androidx.core`，未在 `build.gradle` 显式声明。
5. **Glide**：`Glide.with(ctx).asBitmap().load(Object).placeholder(int).error(int).apply(RequestOptions).into(ImageView)`，
   `RequestOptions.transform(new CenterCrop(), new RoundedCorners(px))`（Glide 4.16）。
6. **`ImgUtil`**：`isBase64Image(String)`、`decodeBase64ToBitmap(String)`、`getImageModel(String)`（公开静态，不依赖 AutoSize）；
   `DefaultConfig.checkReplaceProxy(String)`（入参为空会 NPE，已在调用前判空）。
7. **`SourceViewModel`**：`getSort(String)`、`getList(MovieSort.SortData, int)`、`getList(String, String)`（两参重载，约 621 行）、
   `getDetail(String, String)`、`getSearch(String, String, String)`、`action(String, String)`、`clearSortCache(String)`、
   `clearRuntimeCache()`；字段 `sortResult / listResult / detailResult / actionResult`。
8. **`ApiConfig`**：`getSearchSourceBeanList()`（内部字段未初始化时会 NPE，已 try/catch 回退 `getSourceBeanList()`）、
   `getSwitchSourceBeanList()`、`getSource(String)`、`setSourceBean(SourceBean)`、`getHomeSourceBean()`、`clearSpiderCache()`。
9. **其他**：`SearchHelper.getSourcesForSearch()` / `sortSearchResults(List, String)`；`HistoryHelper` 全部方法；
   `JsLoader.stopAll()`；`OkGo.getInstance().cancelTag(String)`；`FileUtils.getCachePath()/cleanDirectory(File)/clearSpiderCacheFiles()`；
   `PlayerHelper.getScaleName(int)`；`DeviceMode.getMode()/setMode(int)`；`DefaultConfig.adjustSort(String, List, boolean)` /
   `getAppVersionName(Context)`；`RoomDataManger` 各方法；`Movie.Video` 的 `state / note / tag / action / sourceKey`；
   `MovieSort.SortData` 的 `filters / filterSelect / filterSelectCount()`；`AbsXml.movie.pagecount`。
10. **资源 / 属性**：`android:indeterminateTint`（API 21+）、`?attr/selectableItemBackground(Borderless)`、`app:tint`、
    `drawable/` 下的矢量图（`android:fillColor="#FFFFFFFF"`，minSdk 21）。`R.*.m_*` 引用共 198 处，已用脚本核对全部有定义；
    所有 `m_*.xml` 已通过 XML 格式校验。

## 5. 已知缺口 / 没做的部分

- **播放器界面仍是电视端 `PlayFragment`**（横屏、AutoSize 1280 缩放、VodController 触控手势），
  `MobilePlayActivity` 只是容器；没有为手机重做播放控件。
- **没有做“换源”**（电视端 DetailActivity 的多站点 fallback 搜索）：详情页只提供“搜索其他来源”按钮跳到搜索页。
- **首页“推荐”不分页**；`folder` 目录只支持一层（返回键直接回到当前分类 / 推荐）。
- **搜索超时策略比电视端简单**：固定 6 线程 + 25 秒总超时，没有电视端的 15 秒单站超时和分批调度；
  超时后迟到的站点结果会被丢弃。
- **直播**直接打开电视端 `LivePlayActivity`（横屏电视界面），没有手机端直播页。
- **设置页未包含**：本地文件配置（`clan://`）、扫码、备份 / 恢复、播放器 / 渲染方式、首页数据来源、历史条数、
  弹幕、搜索站点勾选等电视端设置项。直播接口只提供文本输入。
- 底部导航是自绘的 4 个条目（没有用 `BottomNavigationView`，避免额外的 menu 资源和主题依赖）。
- 资源里 `m_divider`、`m_ic_filter`、`m_mask`、`m_source_unknown` 暂未使用。
- 未做真机 / 模拟器验证：只做了 XML 格式校验、`R.*.m_*` 引用核对、括号配平检查。

## 6. 需要主会话处理的地方

1. 编译并修复第 4 节列出的调用点（尤其是 `MobileTheme` / `BottomSheetDialog` 和 `MobilePlayActivity`）。
2. 确认 Manifest 中对已有 `MobileHomeActivity` 条目的属性补充（`portrait` + `MobileTheme`）是否接受。
3. 真机验证两点：手机端 dp 尺寸是否正常（AutoSize 还原是否生效）；`MobilePlayActivity` 中 `PlayFragment` 的触控手势是否正常。
