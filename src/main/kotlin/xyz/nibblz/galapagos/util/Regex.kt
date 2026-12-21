package xyz.nibblz.galapagos.util

fun MatchGroupCollection.getInt(value: String): Int? {
    return get(value)?.value?.toIntOrNull()
}