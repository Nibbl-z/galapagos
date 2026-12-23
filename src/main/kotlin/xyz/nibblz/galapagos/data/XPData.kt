package xyz.nibblz.galapagos.data

data class XPData(
    val basicStatisticTable: HashMap<String, Int> = hashMapOf(),
    val customStatisticTables: HashMap<String, HashMap<Int, Int>> = hashMapOf()
)