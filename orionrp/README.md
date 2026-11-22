# โมเดล boss สำหรับ OrionRP

โฟลเดอร์นี้คือเนื้อหาของ OrionRP ที่ CelestiRift ใช้ คัดลอกโฟลเดอร์ `contents/celestirift/`
ไปไว้ที่ `plugins/OrionRP/contents/celestirift/` ของเซิร์ฟเวอร์ แล้วสั่ง `/orp rebuild`

```
contents/celestirift/models/animated/ignareth.bbmodel   →  id: celestirift:ignareth
```

## Ignareth (เทพไฟผู้กลืนดวงดาว)

`ignareth.bbmodel` เป็น **โมเดลตั้งต้น** ที่ใช้งานได้ทันที เป็นหุ่นบล็อกๆ มีกระดูก (bone) และ
animation ครบทุกชื่อที่ boss เรียกใช้ เปิดใน Blockbench แล้วปั้นทับได้เลย หรือจะทำไฟล์ใหม่ทั้งหมดก็ได้
ขอแค่ใช้ **ชื่อ animation ตามตารางข้างล่าง**

`bosses/ignareth.yml` มี `model: celestirift:ignareth` อยู่แล้ว เมื่อ OrionRP มีโมเดลนี้ boss จะล่องหน
แล้วสวมโมเดลแทน ถ้าไม่มี OrionRP หรือยังไม่มีโมเดล boss จะเป็น Wither Skeleton ยักษ์ตามเดิม

### ขนาดและทิศ

- **Generic Model** ใน Blockbench (แบบ Java Block/Item ไม่มีแท็บ Animate)
- เท้าอยู่ที่ **y = 0** ที่จุดกึ่งกลาง (0, 0, 0) โมเดลขี่อยู่ที่เท้าของ boss
- 16 px = 1 บล็อก boss มี `scale: 2.2` ฮิตบ็อกซ์สูงราว 5.3 บล็อก ≈ **85 px** กว้าง ≈ 1.5 บล็อก
  โมเดลตั้งต้นสูง 92 px รวมวงแหวน **โมเดลไม่ถูกย่อขยายตาม `scale`** ให้ปั้นที่ขนาดจริงเลย
- หน้าของตัวละครหันไปทาง **North (-Z)** ถ้าในเกมหันกลับด้าน ให้หมุน group `root` 180° รอบแกน Y
- ชิ้นใหญ่ได้ไม่จำกัด OrionRP ย่อแต่ละ bone ให้พอดีขอบเขตของ Minecraft แล้วขยายกลับให้เอง
- ทุก group = ItemDisplay หนึ่งตัว ชิ้นที่ไม่ต้องขยับแยกกัน รวมไว้ใน group เดียวกัน
- texture ฝังในไฟล์ `.bbmodel` ได้เลย ส่วนที่ควรเรืองแสงตั้ง Light Emission เป็น 15 (โมเดลตั้งต้นทำไว้ที่มงกุฎ
  วงแหวน หัว และแกนดาวที่อก)

### กระดูกในโมเดลตั้งต้น

```
root
├── leg_l, leg_r
└── torso
    ├── star_core          ดวงดาวที่อก (พองตอน Supernova)
    ├── head
    │   ├── crown
    │   └── halo           วงแหวนหลังหัว (หมุนตลอด)
    ├── arm_l, arm_r       มีเปลวไฟที่มือ
```

ชื่อ bone จะเปลี่ยน เพิ่ม หรือลบก็ได้ CelestiRift สนใจแค่ **ชื่อ animation**

### Animation ที่ boss ใช้

| ชื่อ | Loop | เล่นเมื่อ | ความยาวแนะนำ |
|---|---|---|---|
| `idle` | loop | ยืนนิ่ง (อัตโนมัติ) | 2 วินาที |
| `walk` | loop | กำลังเดิน (อัตโนมัติ) | 1 วินาที |
| `attack` | once | ตีระยะประชิด และตอน Flame Step | ≤ 0.6 วินาที |
| `spawn` | once | เกิด (ตอนดาวตก) | ≤ 2.5 วินาที |
| `brand` | once | Brand: ชี้ลำไฟ | ≤ 0.75 วินาที |
| `starfall` | once | Starfire Volley: ชูแขนเรียกดาว | ≤ 1.25 วินาที |
| `flare` | once | Solar Flare: ย่อตัวแล้วระเบิดไฟออก | ≤ 1.5 วินาที |
| `summon` | once | Constellation: เรียก Starborn | ≤ 2 วินาที |
| `supernova` | once | Supernova: ดาวที่อกพองแล้วยุบ | ≤ 3.5 วินาที |
| `enrage` | once | Sun Eater: คำราม | ≤ 2 วินาที |
| `death` | **hold** | ตาย: เล่นตรงที่ล้ม แล้วโมเดลหายไปหลัง 3 วินาที | ≤ 3 วินาที |

- ไม่จำเป็นต้องมีครบ ถ้าโมเดลไม่มี animation ชื่อไหน boss จะข้ามไปเฉยๆ
- ระหว่างเล่น animation ของท่า ระบบจะพักการสลับ idle/walk ตามค่า `lock` (tick) ใน
  `skills/bosses/ignareth.yml` เช่น `- animate: { name: supernova, lock: 70 }` ถ้าทำ animation ยาวขึ้น
  ให้เพิ่ม `lock` ตาม (20 tick = 1 วินาที)

### ลองในเกม

```text
/orp rebuild
/orp model list                     ต้องเห็น celestirift:ignareth และชื่อ animation
/cr reload
/cr boss spawn Ignareth
```

ดู animation ทีละตัวโดยไม่ต้องสู้: `/orp model spawn celestirift:ignareth` แล้ว `/orp model play supernova`

ถ้า `/cr validate` บอกว่า `OrionRP has no model 'celestirift:ignareth'` แปลว่ายังไม่ได้วางไฟล์หรือยังไม่ได้ `/orp rebuild`

### ข้อควรรู้

- boss ที่สวมโมเดลจะล่องหนและไม่ถืออาวุธ เอฟเฟกต์ Glowing (เช่นจาก rune ธาตุแสง) จะถูกลบออก
  เพราะเส้นขอบจะเผยร่างที่ซ่อนอยู่
- ป้ายชื่อและแถบเลือดของ boss ยังทำงานตามปกติ ป้ายชื่ออยู่เหนือฮิตบ็อกซ์
- ต้องใช้ OrionRP เวอร์ชันที่มีระบบโมเดล Blockbench ถ้าเก่ากว่านั้น CelestiRift จะเตือนครั้งเดียว และ boss จะใช้ร่างปกติ
