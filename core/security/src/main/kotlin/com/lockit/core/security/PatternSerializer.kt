package com.lockit.core.security

object PatternSerializer {
    const val MIN_NODE_INDEX = 0
    const val MAX_NODE_INDEX = 8
    const val DEFAULT_MIN_NODES = 4
    private const val SEPARATOR = ","

    fun isValid(nodes: List<Int>, minNodes: Int = DEFAULT_MIN_NODES): Boolean = nodes.size >= minNodes &&
        nodes.all { it in MIN_NODE_INDEX..MAX_NODE_INDEX } &&
        nodes.distinct().size == nodes.size

    fun serialize(nodes: List<Int>, minNodes: Int = DEFAULT_MIN_NODES): String {
        require(isValid(nodes, minNodes)) {
            "Pattern must have at least $minNodes unique nodes in $MIN_NODE_INDEX..$MAX_NODE_INDEX"
        }
        return nodes.joinToString(separator = SEPARATOR)
    }

    fun deserialize(serialized: String): List<Int> {
        require(serialized.isNotBlank()) { "Serialized pattern must not be blank" }
        val nodes =
            serialized.split(SEPARATOR).map { token ->
                token.toIntOrNull() ?: throw IllegalArgumentException("Invalid pattern node: $token")
            }
        require(isValid(nodes, minNodes = 1)) { "Serialized pattern contains invalid or duplicate nodes" }
        return nodes
    }
}
