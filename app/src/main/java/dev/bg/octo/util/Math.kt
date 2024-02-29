package dev.bg.octo.util

// mpan[-1] is a check digit
// checksum = sum(for char in (mpan - 1) (char * next prime (minus 11))) % 11 % 10
fun isValidMpan(
    mpan: String
): Boolean {
    if (mpan.length != 13) return false
    return listOf(3, 5, 7, 13, 17, 19, 23, 29, 31, 37, 41, 43).reduceIndexed { idx, s, p ->
        s + (mpan[idx].digitToInt() * p)
    } % 11 % 10 == mpan.last().digitToInt()
}