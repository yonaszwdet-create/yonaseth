package et.yoni.amharickeyboard

import org.junit.Assert.assertEquals
import org.junit.Test

class FidelEngineTest {

    /** Applies engine edits to a StringBuilder, like the editor would. */
    private fun type(s: String): String {
        val e = FidelEngine()
        val sb = StringBuilder()
        for (c in s) {
            // "<" stands for the backspace key.
            val ed = if (c == '<') (e.backspace() ?: Edit(1, "").also { e.reset() }) else e.input(c)
            sb.setLength(sb.length - ed.deleteBefore)
            sb.append(ed.insert)
        }
        return sb.toString()
    }

    @Test fun selam() = assertEquals("ሰላም", type("selam"))
    @Test fun amharic() = assertEquals("አማርኛ", type("amarnya"))
    @Test fun addisAbaba() = assertEquals("አዲስ አበባ", type("adis abeba"))
    @Test fun ena() = assertEquals("እና", type("ena"))
    @Test fun digraphs() = assertEquals("ሸ ቸ ዠ ኸ", type("she che zhe khe"))
    @Test fun fifthOrder() = assertEquals("ቤት", type("bEt"))
    @Test fun seventhOrder() = assertEquals("ቦታ", type("bota"))
    @Test fun emphatics() = assertEquals("ጠ ጨ ጸ ጰ", type("Te Ce Se Pe"))
    @Test fun sixthOrderAlone() = assertEquals("ስ", type("s"))
    @Test fun apostropheSplitsDigraph() = assertEquals("ስሃ", type("s'ha"))
    @Test fun ieGivesFifthOrder() = assertEquals("ቤት", type("biet"))
    @Test fun loneIe() = assertEquals("ኤ", type("ie"))
    @Test fun labializedMua() = assertEquals("ሟ", type("mua"))
    @Test fun labializedGua() = assertEquals("ጓ", type("gua"))
    @Test fun labializedQua() = assertEquals("ቋ", type("qua"))
    @Test fun labializedKuE() = assertEquals("ኴ", type("kuE"))
    @Test fun doubleS() = assertEquals("ሣ", type("ssa"))
    @Test fun doubleH() = assertEquals("ኃ", type("hha"))
    @Test fun uThenOtherVowelStaysSeparate() = assertEquals("ቡእ", type("bue"))
    @Test fun noLabializedForW() = assertEquals("ዉአ", type("wua"))
    @Test fun backspaceStepsBackToSixthOrder() = assertEquals("ስ", type("se<"))
    @Test fun backspaceThenNothing() = assertEquals("", type("se<<"))
    @Test fun backspaceThenNewVowel() = assertEquals("ሲ", type("se<i"))
    @Test fun backspaceOnFifthOrder() = assertEquals("ብ", type("bie<"))
    @Test fun backspaceDeletesLoneVowel() = assertEquals("", type("a<"))
    @Test fun backspaceAfterSpaceDeletesSpace() = assertEquals("ስ", type("s <"))
}
