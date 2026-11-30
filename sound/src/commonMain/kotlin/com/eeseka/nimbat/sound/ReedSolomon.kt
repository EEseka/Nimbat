package com.eeseka.nimbat.sound

/*
 * Reed–Solomon over GF(256), as in QR codes and CDs: [reedSolomonEncode] adds check bytes, [reedSolomonDecode]
 * repairs up to half as many wrong bytes. Polynomials are coefficient lists, highest power first; adding is XOR.
 */

/** The 8-bit field's reducing polynomial: x⁸ + x⁴ + x³ + x² + 1. */
private const val FIELD_POLYNOMIAL = 0x11D

/** `exp[i]` = 2ⁱ in the field, doubled in length so a sum of two logs never needs wrapping. */
private val exp = IntArray(512).also { table ->
    var x = 1
    for (i in 0 until 255) {
        table[i] = x
        x = x shl 1
        if (x and 0x100 != 0) x = x xor FIELD_POLYNOMIAL
    }
    for (i in 255 until 512) table[i] = table[i - 255]
}

/** `log[x]` = i where 2ⁱ = x (`log[0]` is unused). */
private val log = IntArray(256).also { table -> for (i in 0 until 255) table[exp[i]] = i }

private fun mul(a: Int, b: Int): Int = if (a == 0 || b == 0) 0 else exp[log[a] + log[b]]

private fun div(a: Int, b: Int): Int = if (a == 0) 0 else exp[(log[a] + 255 - log[b]) % 255]

private fun inverse(a: Int): Int = exp[255 - log[a]]

private fun powerOfTwo(n: Int): Int = exp[((n % 255) + 255) % 255]

private fun scale(p: IntArray, x: Int): IntArray = IntArray(p.size) { mul(p[it], x) }

private fun add(p: IntArray, q: IntArray): IntArray {
    val r = IntArray(maxOf(p.size, q.size))
    p.indices.forEach { r[it + r.size - p.size] = p[it] }
    q.indices.forEach { r[it + r.size - q.size] = r[it + r.size - q.size] xor q[it] }
    return r
}

private fun multiply(p: IntArray, q: IntArray): IntArray {
    val r = IntArray(p.size + q.size - 1)
    for (j in q.indices) for (i in p.indices) r[i + j] = r[i + j] xor mul(p[i], q[j])
    return r
}

private fun evaluate(p: IntArray, x: Int): Int = p.fold(0) { y, coefficient -> mul(y, x) xor coefficient }

/** (x − 2⁰)(x − 2¹)…(x − 2ⁿ⁻¹): every codeword is a multiple of it, so it's zero at each of those points. */
private fun generator(checkBytes: Int): IntArray =
    (0 until checkBytes).fold(intArrayOf(1)) { g, i -> multiply(g, intArrayOf(1, powerOfTwo(i))) }

/** [data] followed by [checkBytes] check bytes: the remainder of data × xⁿ divided by the generator. */
internal fun reedSolomonEncode(data: ByteArray, checkBytes: Int): ByteArray {
    require(data.size + checkBytes <= 255) { "a codeword holds at most 255 bytes" }
    val g = generator(checkBytes)
    val work = IntArray(data.size + checkBytes)
    data.indices.forEach { work[it] = data[it].toInt() and 0xFF }
    for (i in data.indices) {
        val coefficient = work[i]
        if (coefficient != 0) for (j in 1 until g.size) work[i + j] = work[i + j] xor mul(g[j], coefficient)
    }
    return data + ByteArray(checkBytes) { work[data.size + it].toByte() }
}

/**
 * The data part of [codeword] with any wrong bytes repaired, or null when more bytes are wrong than
 * [checkBytes] ÷ 2 (or the damage can't be pinned down).
 */
internal fun reedSolomonDecode(codeword: ByteArray, checkBytes: Int): ByteArray? {
    val received = IntArray(codeword.size) { codeword[it].toInt() and 0xFF }
    val syndromes = syndromes(received, checkBytes)
    if (syndromes.all { it == 0 }) return codeword.copyOfRange(0, codeword.size - checkBytes)

    val locator = errorLocator(syndromes, checkBytes) ?: return null
    val positions = errorPositions(locator, received.size) ?: return null
    val repaired = correct(received, syndromes, positions) ?: return null
    if (syndromes(repaired, checkBytes).any { it != 0 }) return null
    return ByteArray(codeword.size - checkBytes) { repaired[it].toByte() }
}

/** The codeword evaluated at each generator root: all zero when nothing changed on the way. */
private fun syndromes(received: IntArray, checkBytes: Int): IntArray =
    IntArray(checkBytes) { evaluate(received, powerOfTwo(it)) }

/** Berlekamp–Massey: the smallest polynomial whose roots mark the wrong bytes. */
private fun errorLocator(syndromes: IntArray, checkBytes: Int): IntArray? {
    var locator = intArrayOf(1)
    var previous = intArrayOf(1)
    for (i in 0 until checkBytes) {
        var delta = syndromes[i]
        for (j in 1 until locator.size) {
            if (i - j >= 0) delta = delta xor mul(locator[locator.size - 1 - j], syndromes[i - j])
        }
        previous += 0
        if (delta != 0) {
            if (previous.size > locator.size) {
                val grown = scale(previous, delta)
                previous = scale(locator, inverse(delta))
                locator = grown
            }
            locator = add(locator, scale(previous, delta))
        }
    }
    val firstNonZero = locator.indexOfFirst { it != 0 }
    if (firstNonZero < 0) return null
    locator = locator.copyOfRange(firstNonZero, locator.size)
    return if ((locator.size - 1) * 2 > checkBytes) null else locator
}

/** Chien search: tries every position and keeps those where the locator is zero. */
private fun errorPositions(locator: IntArray, length: Int): List<Int>? {
    val reversed = locator.reversedArray()
    val positions = (0 until length).filter { evaluate(reversed, powerOfTwo(it)) == 0 }.map { length - 1 - it }
    return if (positions.size == locator.size - 1) positions else null
}

/** Forney: works out how far off each wrong byte is and XORs the difference away. */
private fun correct(received: IntArray, syndromes: IntArray, positions: List<Int>): IntArray? {
    val powers = positions.map { received.size - 1 - it }
    val locator = powers.fold(intArrayOf(1)) { l, p -> multiply(l, intArrayOf(powerOfTwo(p), 1)) }
    val paddedReversed = syndromes.reversedArray() + 0
    val product = multiply(paddedReversed, locator)
    val evaluator = product.copyOfRange(product.size - locator.size, product.size)

    val repaired = received.copyOf()
    val roots = powers.map { powerOfTwo(it) }
    for ((i, root) in roots.withIndex()) {
        val rootInverse = inverse(root)
        var derivative = 1
        for ((j, other) in roots.withIndex()) if (j != i) derivative = mul(derivative, 1 xor mul(rootInverse, other))
        if (derivative == 0) return null
        val y = mul(root, evaluate(evaluator, rootInverse))
        repaired[positions[i]] = repaired[positions[i]] xor div(y, derivative)
    }
    return repaired
}
