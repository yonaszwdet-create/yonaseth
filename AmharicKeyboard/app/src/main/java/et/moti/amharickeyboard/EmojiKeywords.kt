package et.moti.amharickeyboard

/** Word to emoji search. Each line: keywords, a colon, then emoji in the order they are offered. */
object EmojiKeywords {

    private const val DATA = """
love heart romance valentine ፍቅር ልብ: ❤️ 😍 🥰 😘 💕 💖 💘 💞 💓 💗 😻 💑 💏 🫶
like thumbs good ok approve: 👍 👌 💯 ✅ 🙌 👏
happy smile joy glad ደስታ: 😀 😃 😄 😁 😊 🙂 😆 🥳 😎
laugh lol funny haha lmao ሳቅ: 😂 🤣 😆 😹 😄 😅
cry sad tears sorrow ሀዘን ለቅሶ: 😢 😭 🥲 😞 😔 😿 💔
angry mad rage upset: 😠 😡 🤬 😤 👿 💢
sleep tired sleepy bed night: 😴 😪 💤 🛌 🥱 🌙
kiss: 😘 😗 😚 😙 💋 😽
hug thanks thank grateful please: 🤗 🙏 🫶 🤝 ❤️
hello hi hey wave bye goodbye ሰላም: 👋 🙋 🤚 🖐️ ✋
peace calm: ☮️ ✌️ 🕊️ 🧘 😌 🌿
pray prayer god bless faith church mosque: 🙏 🕊️ ✝️ ☪️ ⛪ 🕌 🛐
congratulations congrats party celebrate celebration birthday: 🎉 🥳 🎊 🎂 🎈 🎁 🍾 🥂 👏
cake birthday dessert: 🎂 🍰 🧁 🍮 🎉
gift present: 🎁 🎀 🎊
fire hot lit flame እሳት: 🔥 🌶️ 🥵 ❤️‍🔥 💥
cool sunglasses awesome: 😎 🆒 🤙 😏 🕶️
think thinking idea question wonder: 🤔 💭 💡 🧐 ❓
idea bulb light: 💡 🔦 ✨ 🧠
surprise shock wow omg: 😮 😲 😱 🤯 😳 🙀
shy blush embarrassed: 😳 🥺 ☺️ 🙈 😊
sick ill ache pain fever: 🤒 🤕 🤢 🤮 😷 🤧 🥴
ghost scary halloween spooky: 👻 🎃 💀 😱 🕷️ 🦇
skull dead death: 💀 ☠️ 😵 ⚰️
money cash rich pay pay dollar price: 💰 💵 💸 🤑 💳 🪙 💴 💶
work job office business: 💼 💻 🏢 📊 🖥️ 👔 📈
phone call mobile text message: 📱 📞 ☎️ 📲 💬 📩
computer laptop code: 💻 🖥️ ⌨️ 🖱️ 👨‍💻
mail email letter: ✉️ 📧 📩 💌 📨
home house: 🏠 🏡 🏘️ 🛖
school study book read learn education: 📚 📖 🎓 ✏️ 📝 🏫 🧠
music song sing dance: 🎵 🎶 🎤 🎧 🎸 🎹 🥁 🎷 🎺 💃 🕺
movie film cinema tv: 🎬 🍿 🎥 📽️ 📺 🎞️
game play gaming: 🎮 🕹️ 🎲 ♟️ 🎯 🎰 🧩
football soccer sport goal: ⚽ 🥅 🏆 🥇 🏟️ 👟
basketball: 🏀 ⛹️ 🏆
run running race marathon athlete: 🏃 🏅 🥇 👟 🏃‍♀️ 🏁
win winner champion trophy first: 🏆 🥇 🏅 🎖️ 👑 🥳
flag country: 🏁 🚩 🏳️ 🏴 🎌 🇪🇹
ethiopia ethiopian addis habesha ኢትዮጵያ: 🇪🇹 ☕ 🦁 🏔️ 🌍 🍽️
coffee buna tea ቡና ሻይ: ☕ 🫖 🍵 ☺️ 🫘
food eat hungry dinner lunch breakfast meal ምግብ: 🍽️ 🍴 🍕 🍔 🍟 🍝 🍛 🥗 🍳 🥘
pizza: 🍕 🧀 🍅
burger hamburger: 🍔 🍟 🥤
rice: 🍚 🍛 🍙 🍘
bread injera: 🍞 🥖 🥐 🫓 🥯 🥪
meat steak beef chicken: 🥩 🍗 🍖 🥓 🍔 🌭
fruit apple banana orange: 🍎 🍌 🍊 🍉 🍇 🍓 🥭 🍍 🍑
vegetable salad: 🥗 🥕 🥦 🥬 🥒 🌽 🍅
drink water juice beer wine cheers: 🥤 🍹 🍺 🍻 🍷 🥂 🍸 💧 🧃
water rain wet: 💧 🌧️ ☔ 🌊 🚰 💦
sun sunny summer hot weather: ☀️ 🌞 🌤️ 🔆 🌅 😎
moon star night sky: 🌙 ⭐ 🌟 ✨ 🌠 🌌 🌛
rain cloud storm: 🌧️ ⛈️ ☔ ☁️ 🌩️ 🌦️
snow cold winter ice: ❄️ ☃️ ⛄ 🥶 🧊 🌨️
flower flowers rose garden: 🌹 🌷 🌸 🌺 🌻 💐 🌼 🪻
tree plant nature green: 🌳 🌲 🌴 🌱 🌿 🍀 🌾
dog puppy: 🐶 🐕 🐩 🦮 🐾
cat kitten: 🐱 🐈 😺 😸 😻 🐾
lion king: 🦁 👑 🐯
monkey: 🐵 🐒 🙈 🙉 🙊
cow milk: 🐮 🐄 🥛 🐂
horse: 🐴 🐎 🏇 🦄
bird fly: 🐦 🕊️ 🦅 🦉 🦜 🐧 🦆
fish sea ocean beach: 🐟 🐠 🐡 🌊 🏖️ 🐬 🐳 🏝️
bee honey: 🐝 🍯 🌻
car drive taxi: 🚗 🚕 🚙 🚓 🚌 🏎️ 🚘
bus transport: 🚌 🚍 🚎 🚐 🚏
plane flight airport travel trip: ✈️ 🛫 🛬 🧳 🌍 🗺️ 🛩️
train: 🚆 🚄 🚅 🚂 🚇 🚊
bike bicycle: 🚲 🚴 🛵 🏍️
ship boat: 🚢 ⛵ 🛥️ 🚤 ⚓
rocket space: 🚀 🛸 🌌 🪐 👨‍🚀 🌠
earth world globe: 🌍 🌎 🌏 🌐 🗺️
time clock late wait: ⏰ ⌚ 🕐 ⏳ ⌛ 🕰️
alarm wake morning: ⏰ ☀️ 🌅 ☕ 🥱
calendar date: 📅 📆 🗓️
check yes done correct right: ✅ ✔️ ☑️ 👍 🆗
no wrong cancel stop forbidden: ❌ 🚫 ⛔ 🛑 🙅 👎
warning danger alert caution: ⚠️ 🚨 ❗ ‼️ ⛔
question help ask: ❓ ❔ 🤔 🆘 🙋
new: 🆕 ✨ 🌟 🆒
free: 🆓 🎁
sos emergency help: 🆘 🚨 🚑 🚒 🚓
hospital doctor medicine health: 🏥 👨‍⚕️ 👩‍⚕️ 💊 💉 🩺 🩹
baby child kid: 👶 🧒 👧 👦 🍼 🧸
family: 👪 👨‍👩‍👧 👨‍👩‍👧‍👦 👩‍👧 👨‍👧 ❤️
man boy guy: 👨 👦 🧔 👱 🧑
woman girl lady: 👩 👧 👱‍♀️ 👸 💁‍♀️
friend friends best buddy: 🤝 👫 👬 👭 🫂 🤗 😊
strong muscle power strength gym: 💪 🏋️ 🦾 🔥 🥊
eyes look see watch: 👀 👁️ 🔍 👓 😳
brain smart clever mind: 🧠 💡 🤓 🧐 📚
ear listen hear: 👂 🎧 🔊 📢
kiss lips mouth: 💋 👄 😘 🫦
shoe shoes boots: 👟 👞 👠 🥾 👢
clothes shirt dress wear: 👕 👗 👖 🧥 👔 👚 🧣
hat cap: 🎩 🧢 👒 🎓 ⛑️
bag shopping shop buy sale: 🛍️ 🛒 👜 💳 🏷️ 🎁
key lock secret password: 🔑 🔒 🔓 🗝️ 🔐 🤫
tool fix repair build: 🔧 🔨 🛠️ ⚙️ 🪛 🧰
light bulb lamp: 💡 🔦 🕯️ 🪔
ring wedding marry marriage engaged: 💍 👰 🤵 💒 💑 ❤️
diamond gem jewel: 💎 💍 ✨ 👑
crown queen princess: 👑 👸 🤴 🫅
star stars favorite: ⭐ 🌟 ✨ 💫 🌠 🤩
rainbow pride: 🌈 🏳️‍🌈 ☀️ 🦄
magic wand: 🪄 ✨ 🔮 🧙 🎩
robot ai: 🤖 🦾 💻 👾
alien ufo: 👽 👾 🛸 🌌
poop: 💩 🤢 😂
clown joke: 🤡 😂 🤣 🃏
zzz: 💤 😴
ok okay: 👌 🆗 ✅ 👍
yes: ✅ 👍 😊 🙆
please beg: 🙏 🥺 😢 🥹
sorry apologize: 🙏 😔 😞 🥺 🙇
welcome: 🙏 🤗 👋 🏠 😊
good luck luck lucky: 🍀 🤞 🎰 🌈 ⭐
night sleep: 🌙 🌃 🌌 😴 💤
rain umbrella: ☔ 🌂 🌧️
bomb boom explosion: 💣 💥 🧨 🔥
gun police cop: 👮 🚓 🚨 🚔
sword fight war battle: ⚔️ 🗡️ 🛡️ 🥊 💥
"""

    private val index: Map<String, List<String>> by lazy {
        val map = LinkedHashMap<String, MutableList<String>>()
        DATA.lineSequence().forEach { line ->
            val parts = line.split(":", limit = 2)
            if (parts.size != 2) return@forEach
            val words = parts[0].trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
            val emoji = parts[1].trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            words.forEach { w -> map.getOrPut(w) { mutableListOf() }.addAll(emoji) }
        }
        map
    }

    /** Emoji for the last word of [text]. Whole-word matches come first, then words that start with it. */
    fun search(text: String, limit: Int = 24): List<String> {
        val w = text.trim().lowercase().split(' ').lastOrNull().orEmpty()
        if (w.length < 2) return emptyList()
        val exact = index[w].orEmpty()
        val prefix = index.entries.filter { it.key != w && it.key.startsWith(w) }.flatMap { it.value }
        return (exact + prefix).distinct().take(limit)
    }
}
