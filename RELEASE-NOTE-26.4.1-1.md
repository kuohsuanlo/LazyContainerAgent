# 26.4.1-1 — 移植到 Paper 26.4.1

對象:Paper 26.4.1(world_version 5141)、Java 25。**與 26.2-10 不可互換**,各版核心用各版的 jar。

## 改了什麼

- **執行邏輯沒有改**。`template/` 一行未動,對 26.4.1 重編即可;欄位 7、方法 19 與 26.2-10 相同,硬碟格式也相同。
- **新增版本閘門**(`LazyContainerTransformer.linkOk`)。第一次改寫目標類別前,先核對 template 用到的每一個 NMS 方法/欄位
  在這個核心上都存在;缺任何一個就五個目標類別全部維持原版,log 印 `agent DISABLED` 並列出缺哪個。
- **漏斗 hook 命中數不是 2 就警告**(以前只有 0 才警告)。少命中一個只是變慢,不影響資料。

### 為什麼要加版本閘門

`TagValueOutput.createWithContext` 的參數在 26.4 從 `HolderLookup.Provider` 改成 `HolderGetter.Provider`。
26.2 的 jar 掛到 26.4.1:五個類別都改寫成功、沒有 VerifyError、開機 log 看起來完全正常。
但那個方法只在 `shadow=true` 存檔時才會連結,到那時丟 `NoSuchMethodError`,核心接住後**整個 chunk 這次不寫進硬碟**,只留一行 log。
README 以前寫「版本不符會大聲報錯」,對這個組合不成立,已更正。

三種組合都開真伺服器試過(放 4 個箱子 → 存檔 → 重開 → 讀回):

| jar | 核心 | 結果 |
|---|---|---|
| 26.2-10 | 26.4.1 | 開機正常;存檔時 `NoSuchMethodError` → `Failed to save chunk data`;重開後那個 chunk 的箱子不見 |
| 26.4.1-1 | 26.2 | 開機印 `agent DISABLED` 並列出缺的方法;箱子照原版存讀,內容正確 |
| 26.4.1-1 | 26.4.1 | 正常運作,`shadowMismatch=0`,內容正確 |

## 26.4.1 核心的變動,與本 agent 的關係

| 變動 | 影響 |
|---|---|
| NBT 寫入改走 Moonrise 的 `FastNBTSerialiser` | 寫出的內容相同;raw 只活在記憶體,守的是「解回來等於原本的樹」 |
| 唱片機會播放正上方單箱裡的唱片 | 每次換曲會讀那個箱子,箱子因此被解碼。結果正確,只是那一箱省不到 |
| 新事件 `PrepareHopperTransferEvent` | 有外掛監聽時,空箱也會被解碼一次。可忽略 |
| chunk NBT 的 `Status` 鍵改成小寫 `status` | 本 agent 不讀。**但 ChunkGuardAgent 26.2-5 讀的是大寫,在 26.4.1 會靜默失效**,移植前不要掛 |
| `spigot.yml` 內容搬進 Paper 設定 | 首次開機後核對 `hopper-transfer`、`hopper-check`、`hopper-amount` 是否照搬 |

## 升級世界時要注意的(核心自己的行為,不掛 agent 也一樣)

26.4.1 會把舊 chunk 的狀態改成 `noise_biomes` 再補跑一次升級,載入並存檔一次之後才恢復成 `full`。這段期間:

1. **緊鄰「還沒生成的地形」的舊 chunk,可能被鄰格的地物生成蓋到**(岩漿湖、怪物房、苔石堆)。木桶、界伏盒、陷阱箱不在核心的保護名單內,
   被蓋到就直接消失、不會掉落。普通箱子在名單內。升級前先把有容器的邊緣 chunk 外圍補生成一圈。
2. `World.isChunkGenerated`、`loadChunk(x,z,false)`、`getChunkAtAsync(x,z,false)` 對這些 chunk 會回報「沒生成」。
   會依「chunk 不存在」清自己紀錄的外掛(箱子商店、鎖箱、倉庫類),升級期間先關掉它們的自動清理。

以上兩點由閱讀核心原始碼得出。
