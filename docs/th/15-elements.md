# 15. ธาตุ (Elements)

[← สารบัญ](index.md) · [English](../en/15-elements.md)

ระบบธาตุทำงานแบบ Warframe ใส่ **rune ธาตุ** ลงอาวุธ แล้วการโจมตีจะได้ดาเมจธาตุเพิ่ม และมีโอกาส
ติด **สถานะ** ถ้าธาตุพื้นฐานสองชนิดที่ต่างกันอยู่ติดกัน จะผสมเป็นธาตุที่แรงกว่า

## ในเกม

แจก rune ด้วย `/cr gem FireRune` (มี `FrostRune`, `StormRune`, `ShadowRune`, `HolyRune` ด้วย)
แล้วใส่ใน `/cr socket` คำอธิบายของอาวุธและช่อง **Status** ในเมนู socket จะบอกธาตุที่ได้
เช่น `Elements: ♨ Steam + ⚡ Storm`

ธาตุมีผลกับการตีระยะประชิด ลูกธนูและตรีศูลที่ยิงจากอาวุธนั้น และ (ค่าเริ่มต้น) ดาเมจจาก skill
ขณะถืออาวุธอยู่ เมื่อสถานะติด เป้าหมายจะได้ aura และ action bar จะแสดงสถานะบนตัวมัน
เช่น `Zombie │ ✹2 ❄5`

## การผสม

rune ถูกอ่านตามลำดับช่อง socket

1. ธาตุพื้นฐานที่ซ้ำกันจะรวมเข้าตำแหน่งแรกของมัน (Fire สองเม็ด = Fire หนึ่งตัวที่ได้ค่าของทั้งสองเม็ด)
2. ธาตุพื้นฐานแต่ละตัวจะจับคู่กับตัวถัดไป กลายเป็นธาตุผสม

| ช่อง socket | ผล |
|---|---|
| Fire, Frost, Storm | Steam + Storm |
| Fire, Storm, Frost | Blast + Frost |
| Fire, Fire, Frost | Steam (Fire สองเท่า) |

ธาตุผสมได้ดาเมจเพิ่มและโอกาสติดสถานะของ rune ทั้งสองรวมกัน

## ธาตุที่มากับ plugin

rune พื้นฐานแต่ละเม็ดเพิ่มดาเมจ 25% ของการโจมตีครั้งนั้น และมีโอกาสติดสถานะ 20%

| ธาตุ | มาจาก | สถานะ |
|---|---|---|
| ✹ Fire | rune | Burn: ดาเมจต่อเนื่อง ซ้อนได้ 5 |
| ❄ Frost | rune | Chill: ช้าลงแบบซ้อน ครบ 5 ชั้นแข็งค้าง 2 วินาที |
| ⚡ Storm | rune | Shock: มึนสั้นๆ ไฟฟ้ากระโดดไปศัตรูใกล้ๆ 2 ตัว |
| ☾ Shadow | rune | Decay: ดาเมจต่อเนื่อง ฟื้นเลือดลด 25% ต่อชั้น |
| ☀ Holy | rune | Smite: แสงระเบิด และเรืองแสง |
| ♨ Steam | Fire + Frost | ควันลวกและทำให้ตาบอดรอบเป้าหมาย |
| ✸ Blast | Fire + Storm | สะสม 3 ชั้นแล้วระเบิด กระเด็น |
| ☄ Blackfire | Fire + Shadow | ไฟแรง ฟื้นเลือดลด 20% ต่อชั้น |
| ☼ Solar | Fire + Holy | ยิ่งเป้าเลือดน้อยยิ่งแรง |
| ❅ Blizzard | Frost + Storm | Chill รอบเป้าหมาย + สายฟ้ากระโดด |
| ☣ Corrode | Frost + Shadow | เกราะลด 15% ต่อชั้น (สูงสุด 75%) |
| ❖ Crystal | Frost + Holy | ครบ 5 ผลึกแตก ดาเมจ 3 เท่าของการโจมตี |
| ◎ Gravity | Storm + Shadow | ดูดศัตรูรอบๆ เข้าหาเป้าหมาย |
| ✧ Zeal | Storm + Holy | เป้าหมายหันไปตีมอนตัวอื่นที่ใกล้ที่สุด |
| ◐ Eclipse | Shadow + Holy | รับดาเมจทุกแหล่งเพิ่ม 5% ต่อชั้น (สูงสุด 50%) |

## ไฟล์

```
elements.yml                   ธาตุ การผสม settings และตัวคูณตามชนิดมอน
skills/elements/statuses.yml   skill ของสถานะ (Element_Burn, Element_Steam, ...)
gems/elements.yml              rune ธาตุทั้ง 5
```

```yaml
# elements.yml
FIRE:
  name: "<gradient:#ff3d00:#ffb300>Fire</gradient>"
  icon: "<#ff6a00>✹"
  damage: 0.25          # +25% ของการโจมตี ต่อ rune
  status: 0.2           # โอกาสติดสถานะ 20% ต่อ rune (เกิน 1 = ติดหลายครั้ง)
  proc: Element_Burn    # skill ที่ทำงานเมื่อติดสถานะ
  aura: Burn            # aura ที่แสดงจำนวนชั้น
  description: "Burn: damage over time, stacks up to 5."

STEAM:
  combine: [FIRE, FROST]
  proc: Element_Steam
  aura: Scald
```

skill สถานะถูกร่ายโดยผู้โจมตี `@trigger` = เป้าหมาย, origin = เป้าหมาย และ `<power>` = ดาเมจของ
การโจมตีครั้งนั้น ดังนั้น `damage: 0.3` ใน skill สถานะ = 30% ของการโจมตี ใส่ `pierce: true`
ให้ดาเมจสถานะไม่โดนช่วงอมตะหลังโดนตีกลืนไป และ `ignorearmor: true` สำหรับดาเมจต่อเนื่อง
ดาเมจจาก skill สถานะจะไม่ทำให้ติดสถานะซ้ำ

rune คือ gem แบบ passive ที่มี `element:`

```yaml
FireRune:
  type: PASSIVE
  element: FIRE
  tier: 3
```

### Settings

```yaml
settings:
  skill-hits: true           # ธาตุของอาวุธที่ถืออยู่มีผลกับ skill ด้วย
  skill-status-scale: 0.5    # ตัวคูณโอกาสติดสถานะของ skill (AoE โดนหลายตัว)
  show-status: true          # แสดง action bar เมื่อติดสถานะ
```

## จุดอ่อนและค่าต้านทาน

ตัวคูณดาเมจธาตุและดาเมจสถานะ `0` = ไม่โดนเลย และไม่ติดสถานะ

```yaml
# elements.yml - ตามชนิดมอน หรือ UNDEAD สำหรับมอนอันเดดทุกตัว
modifiers:
  UNDEAD: { HOLY: 1.5, SOLAR: 1.5, SHADOW: 0.5 }
  BLAZE: { FIRE: 0, FROST: 1.5 }

# bosses/frost_lord.yml - ค่าของบอสเองมาก่อน
FrostLord:
  elements: { FIRE: 1.5, FROST: 0 }
```

ธาตุผสมที่ไม่ได้ตั้งค่าไว้จะใช้ค่าเฉลี่ยของสองธาตุที่ผสม เช่น Frost Lord รับ Steam ที่
(1.5 + 0) / 2 = 0.75

## เครื่องมือ skill ที่เพิ่มมาพร้อมระบบธาตุ

ใช้ได้กับทุก skill ไม่ใช่แค่ skill สถานะ

| | |
|---|---|
| `damage: { pierce: true }`, `chain: { pierce: true }` | ไม่สนช่วงอมตะหลังโดนตี |
| `aura: { healing: -0.25 }` | ฟื้นเลือดลด 25% ต่อชั้น |
| `aura: { armor: -0.15 }` | เกราะลด 15% ต่อชั้น |
| `push: { from: origin }` | ผลักหรือดูด (`mode: toward`) โดยอิงจุดปะทะ |
| `confuse: { radius: 10 }` | มอนหันไปตีมอนตัวอื่นที่ใกล้ที่สุด (บอสไม่โดน เว้นแต่ `bosses: true`) |
