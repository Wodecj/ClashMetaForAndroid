package com.github.kr328.clash

import com.github.kr328.clash.core.model.Proxy
import com.github.kr328.clash.core.model.ProxyGroup
import org.yaml.snakeyaml.LoaderOptions
import org.yaml.snakeyaml.Yaml
import org.yaml.snakeyaml.constructor.SafeConstructor
import java.io.File
import java.security.MessageDigest

/** Reads the imported profile and existing provider files. Never starts the core or fetches a URL. */
internal object OfflineProxyPreview {
    fun read(directory: File, selected: Map<String, String>): Map<String, ProxyGroup> {
        val config = readYaml(directory.resolve("config.yaml"))
        val groups = config["proxy-groups"].mappings().mapNotNull { group ->
            (group["name"] as? String)?.let { it to group }
        }.toMap()
        val definitions = config["proxies"].mappings()
        val providers = (config["proxy-providers"] as? Map<*, *>).orEmpty()
        val localProviders = mutableMapOf<String, List<Map<*, *>>>()
        val types = mutableMapOf("DIRECT" to "Direct", "REJECT" to "Reject",
            "REJECT-DROP" to "RejectDrop", "PASS" to "Pass", "COMPATIBLE" to "Compatible")
        fun register(items: List<Map<*, *>>): List<String> = items.mapNotNull { item ->
            (item["name"] as? String)?.also { types[it] = item["type"] as? String ?: "" }
        }

        val configured = register(definitions)
        fun provider(name: String): List<Map<*, *>> = localProviders.getOrPut(name) {
            val source = providers[name] as? Map<*, *> ?: return@getOrPut emptyList()
            if (source["type"] == "inline") return@getOrPut source["payload"].mappings()
            val relative = (source["path"] as? String)?.takeIf { it.isNotBlank() } ?: run {
                val url = source["url"] as? String ?: return@getOrPut emptyList()
                val hash = MessageDigest.getInstance("MD5").digest(url.toByteArray(Charsets.UTF_8))
                    .joinToString("") { "%02x".format(it.toInt() and 255) }
                "proxies/$hash"
            }
            val parts = mutableListOf<String>()
            for (part in relative.split('/')) when (part) {
                "", "." -> Unit
                ".." -> if (parts.isNotEmpty()) parts.removeAt(parts.lastIndex) else Unit
                else -> parts.add(part)
            }
            val root = directory.resolve("providers").canonicalFile
            val file = root.resolve(parts.joinToString("/")).canonicalFile
            if (!file.path.startsWith(root.path + File.separator) || !file.isFile)
                return@getOrPut emptyList()
            runCatching { readYaml(file)["proxies"].mappings() }.getOrDefault(emptyList())
        }

        val memberships = groups.mapValues { (_, group) ->
            val providerNames = if (group["include-all"] == true || group["include-all-providers"] == true)
                providers.keys.filterIsInstance<String>() else group["use"].names()
            val included = if (group["include-all"] == true || group["include-all-proxies"] == true)
                configured else emptyList()
            val pattern = (group["filter"] as? String)?.takeIf { it.isNotBlank() }
                ?.let { runCatching { Regex(it) }.getOrNull() }
            val exclude = (group["exclude-filter"] as? String)?.takeIf { it.isNotBlank() }
                ?.let { runCatching { Regex(it) }.getOrNull() }
            val excludedTypes = (group["exclude-type"] as? String).orEmpty().split('|')
            val matching = (included + providerNames.flatMap { register(provider(it)) }).filter {
                (pattern == null || pattern.containsMatchIn(it)) &&
                    (exclude == null || !exclude.containsMatchIn(it)) &&
                    excludedTypes.none { type -> type.isNotEmpty() && type.equals(types[it], true) }
            }
            (group["proxies"].names() + matching).distinct()
        }.toMutableMap()
        if (memberships.isEmpty()) {
            val all = configured + providers.keys.filterIsInstance<String>().flatMap { register(provider(it)) }
            if (all.isNotEmpty()) memberships["GLOBAL"] = (listOf("DIRECT") + all).distinct()
        }

        return memberships.mapNotNull { (name, members) ->
            val candidates = members.filter { it != name && (it in types || it in groups) }
            if (candidates.isEmpty()) return@mapNotNull null
            val groupType = groups[name]?.get("type") as? String
            name to ProxyGroup(
                if (groupType == "select" || (name == "GLOBAL" && name !in groups)) "Selector" else groupType.orEmpty(),
                candidates.map {
                    Proxy(it, it, "", types[it].orEmpty(), 0, it in groups)
                },
                if (groupType == null || groupType == "select")
                    selected[name]?.takeIf { it in candidates } ?: candidates.first() else ""
            )
        }.toMap()
    }

    private fun readYaml(file: File): Map<*, *> {
        val options = LoaderOptions().apply {
            codePointLimit = 8 * 1024 * 1024
            maxAliasesForCollections = 200
        }
        return file.inputStream().buffered().use {
            (Yaml(SafeConstructor(options)).load<Any?>(it) as? Map<*, *>).orEmpty()
        }
    }

    private fun Any?.mappings() = (this as? List<*>).orEmpty().filterIsInstance<Map<*, *>>()
    private fun Any?.names() = (this as? List<*>).orEmpty().filterIsInstance<String>()
}
