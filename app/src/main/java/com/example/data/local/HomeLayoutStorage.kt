package com.example.data.local

import android.content.Context
import com.example.core.LauncherConstants
import com.example.domain.model.HomeItem
import com.example.domain.model.HomeLayout
import com.example.domain.model.HomePage
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class HomeLayoutStorage(private val context: Context) {

  private val layoutFile: File
    get() = File(context.filesDir, LauncherConstants.HOME_LAYOUT_FILE_NAME)

  suspend fun readLayout(): HomeLayout? =
    withContext(Dispatchers.IO) {
      val file = layoutFile
      if (!file.exists()) return@withContext null
      runCatching {
        val raw = file.readText()
        if (raw.isBlank()) return@runCatching null
        decodeLayout(raw)
      }.getOrNull()
    }

  suspend fun writeLayout(layout: HomeLayout) =
    withContext(Dispatchers.IO) {
      val json = encodeLayout(layout)
      val target = layoutFile
      val temp = File(context.filesDir, "${LauncherConstants.HOME_LAYOUT_FILE_NAME}.tmp")
      temp.writeText(json)
      if (target.exists()) {
        target.delete()
      }
      if (!temp.renameTo(target)) {
        target.writeText(json)
        temp.delete()
      }
    }

  companion object {
    fun encodeLayout(layout: HomeLayout): String {
      val sb = StringBuilder()
      sb.append('{')
      sb.append("\"schemaVersion\":").append(layout.schemaVersion).append(',')
      sb.append("\"pages\":[")
      layout.pages.sortedBy { it.index }.forEachIndexed { pageIdx, page ->
        if (pageIdx > 0) sb.append(',')
        sb.append("{\"index\":").append(page.index).append(",\"items\":[")
        page.items.forEachIndexed { itemIdx, item ->
          if (itemIdx > 0) sb.append(',')
          appendItemJson(sb, item)
        }
        sb.append("]}")
      }
      sb.append("],\"dock\":[")
      layout.dockItems.forEachIndexed { idx, item ->
        if (idx > 0) sb.append(',')
        appendItemJson(sb, item)
      }
      sb.append("]}")
      return sb.toString()
    }

    fun decodeLayout(raw: String): HomeLayout {
      val root = JsonParser(raw).parseObject()
      val schemaVersion =
        (root["schemaVersion"] as? Number)?.toInt() ?: LauncherConstants.LAYOUT_SCHEMA_VERSION

      val rawPages = root["pages"] as? List<*> ?: emptyList<Any?>()
      val pages =
        rawPages.mapIndexedNotNull { idx, entry ->
          val pageMap = entry as? Map<*, *> ?: return@mapIndexedNotNull null
          val index = (pageMap["index"] as? Number)?.toInt()?.coerceAtLeast(0) ?: idx
          val rawItems = pageMap["items"] as? List<*> ?: emptyList<Any?>()
          val items =
            rawItems.mapNotNull { itemEntry ->
              val map = itemEntry as? Map<*, *> ?: return@mapNotNull null
              decodeItem(map, isDockOverride = false)
            }
          HomePage(index = index, items = items)
        }
          .ifEmpty { listOf(HomePage(index = 0)) }

      val rawDock = root["dock"] as? List<*> ?: emptyList<Any?>()
      val dockItems =
        rawDock.mapNotNull { itemEntry ->
          val map = itemEntry as? Map<*, *> ?: return@mapNotNull null
          decodeItem(map, isDockOverride = true)
        }

      return HomeLayout(
        pages = pages.sortedBy { it.index }.distinctBy { it.index },
        dockItems = dockItems,
        schemaVersion = schemaVersion,
      )
    }

    private fun appendItemJson(sb: StringBuilder, item: HomeItem) {
      sb.append('{')
      appendStringProp(sb, "id", item.id).append(',')
      sb.append("\"page\":").append(item.page).append(',')
      sb.append("\"row\":").append(item.row).append(',')
      sb.append("\"col\":").append(item.col).append(',')
      sb.append("\"isDock\":").append(item.isDock).append(',')
      when (item) {
        is HomeItem.AppShortcutItem -> {
          appendStringProp(sb, "type", "app").append(',')
          appendStringProp(sb, "componentKey", item.componentKey).append(',')
          appendStringProp(sb, "packageName", item.packageName).append(',')
          appendStringProp(sb, "activityName", item.activityName).append(',')
          appendStringProp(sb, "label", item.label)
          if (!item.shortcutId.isNullOrBlank()) {
            sb.append(',')
            appendStringProp(sb, "shortcutId", item.shortcutId)
          }
        }
        is HomeItem.FolderItem -> {
          appendStringProp(sb, "type", "folder").append(',')
          appendStringProp(sb, "title", item.title).append(',')
          sb.append("\"items\":[")
          item.items.forEachIndexed { idx, child ->
            if (idx > 0) sb.append(',')
            appendItemJson(sb, child)
          }
          sb.append(']')
        }
        is HomeItem.WidgetHomeItem -> {
          appendStringProp(sb, "type", "widget").append(',')
          sb.append("\"appWidgetId\":").append(item.appWidgetId).append(',')
          appendStringProp(sb, "providerPackage", item.providerPackage).append(',')
          appendStringProp(sb, "providerClass", item.providerClass).append(',')
          appendStringProp(sb, "label", item.label).append(',')
          sb.append("\"colSpan\":").append(item.colSpan).append(',')
          sb.append("\"rowSpan\":").append(item.rowSpan)
        }
      }
      sb.append('}')
    }

    private fun appendStringProp(sb: StringBuilder, key: String, value: String): StringBuilder {
      appendEscapedString(sb, key)
      sb.append(':')
      appendEscapedString(sb, value)
      return sb
    }

    private fun appendEscapedString(sb: StringBuilder, value: String) {
      sb.append('"')
      for (ch in value) {
        when (ch) {
          '"' -> sb.append("\\\"")
          '\\' -> sb.append("\\\\")
          '\n' -> sb.append("\\n")
          '\r' -> sb.append("\\r")
          '\t' -> sb.append("\\t")
          else -> sb.append(ch)
        }
      }
      sb.append('"')
    }

    private fun decodeItem(map: Map<*, *>, isDockOverride: Boolean): HomeItem? {
      val type = map["type"] as? String ?: return null
      val id = (map["id"] as? String)?.takeIf { it.isNotBlank() } ?: return null
      val page = (map["page"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
      val row = (map["row"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
      val col = (map["col"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
      val isDock = isDockOverride || (map["isDock"] as? Boolean == true)

      return when (type) {
        "app" -> {
          val pkg = (map["packageName"] as? String)?.takeIf { it.isNotBlank() } ?: return null
          val act = (map["activityName"] as? String)?.takeIf { it.isNotBlank() } ?: return null
          val key = (map["componentKey"] as? String)?.takeIf { it.isNotBlank() } ?: "$pkg/$act"
          val label = (map["label"] as? String)?.takeIf { it.isNotBlank() } ?: pkg
          val shortcutId = (map["shortcutId"] as? String)?.takeIf { it.isNotBlank() }
          HomeItem.AppShortcutItem(
            id = id,
            componentKey = key,
            packageName = pkg,
            activityName = act,
            label = label,
            page = page,
            row = row,
            col = col,
            isDock = isDock,
            shortcutId = shortcutId,
          )
        }
        "folder" -> {
          val title = (map["title"] as? String)?.takeIf { it.isNotBlank() } ?: "Folder"
          val rawChildren = map["items"] as? List<*> ?: return null
          val children =
            rawChildren.mapNotNull { child ->
              val childMap = child as? Map<*, *> ?: return@mapNotNull null
              decodeItem(childMap, isDockOverride = false) as? HomeItem.AppShortcutItem
            }
          if (children.isEmpty()) return null
          HomeItem.FolderItem(
            id = id,
            title = title,
            items = children,
            page = page,
            row = row,
            col = col,
            isDock = isDock,
          )
        }
        "widget" -> {
          val appWidgetId = (map["appWidgetId"] as? Number)?.toInt() ?: return null
          if (appWidgetId < 0) return null
          val pkg = (map["providerPackage"] as? String)?.takeIf { it.isNotBlank() } ?: return null
          val cls = (map["providerClass"] as? String)?.takeIf { it.isNotBlank() } ?: return null
          val label = (map["label"] as? String)?.takeIf { it.isNotBlank() } ?: pkg
          val colSpan = ((map["colSpan"] as? Number)?.toInt() ?: 1).coerceAtLeast(1)
          val rowSpan = ((map["rowSpan"] as? Number)?.toInt() ?: 1).coerceAtLeast(1)
          HomeItem.WidgetHomeItem(
            id = id,
            appWidgetId = appWidgetId,
            providerPackage = pkg,
            providerClass = cls,
            label = label,
            page = page,
            row = row,
            col = col,
            colSpan = colSpan,
            rowSpan = rowSpan,
          )
        }
        else -> null
      }
    }
  }
}

private class JsonParser(private val input: String) {
  private var pos = 0

  fun parseObject(): Map<String, Any?> {
    skipWhitespace()
    expect('{')
    val map = LinkedHashMap<String, Any?>()
    skipWhitespace()
    if (peek() == '}') {
      pos++
      return map
    }
    while (pos < input.length) {
      skipWhitespace()
      val key = parseString()
      skipWhitespace()
      expect(':')
      skipWhitespace()
      map[key] = parseValue()
      skipWhitespace()
      when (peek()) {
        ',' -> pos++
        '}' -> {
          pos++
          return map
        }
        else -> throw IllegalArgumentException("Unexpected char at $pos")
      }
    }
    throw IllegalArgumentException("Unterminated JSON object")
  }

  private fun parseArray(): List<Any?> {
    expect('[')
    val list = ArrayList<Any?>()
    skipWhitespace()
    if (peek() == ']') {
      pos++
      return list
    }
    while (pos < input.length) {
      skipWhitespace()
      list.add(parseValue())
      skipWhitespace()
      when (peek()) {
        ',' -> pos++
        ']' -> {
          pos++
          return list
        }
        else -> throw IllegalArgumentException("Unexpected char in array at $pos")
      }
    }
    throw IllegalArgumentException("Unterminated JSON array")
  }

  private fun parseValue(): Any? {
    skipWhitespace()
    return when (val c = peek()) {
      '{' -> parseObject()
      '[' -> parseArray()
      '"' -> parseString()
      't' -> {
        expectLiteral("true")
        true
      }
      'f' -> {
        expectLiteral("false")
        false
      }
      'n' -> {
        expectLiteral("null")
        null
      }
      '-', in '0'..'9' -> parseNumber()
      else -> throw IllegalArgumentException("Unexpected value '$c' at $pos")
    }
  }

  private fun parseString(): String {
    expect('"')
    val sb = StringBuilder()
    while (pos < input.length) {
      val c = input[pos++]
      if (c == '"') return sb.toString()
      if (c == '\\') {
        if (pos >= input.length) throw IllegalArgumentException("Unterminated escape")
        when (val esc = input[pos++]) {
          '"', '\\', '/' -> sb.append(esc)
          'n' -> sb.append('\n')
          'r' -> sb.append('\r')
          't' -> sb.append('\t')
          'b' -> sb.append('\b')
          'u' -> {
            val hex = input.substring(pos, pos + 4)
            sb.append(hex.toInt(16).toChar())
            pos += 4
          }
          else -> sb.append(esc)
        }
      } else {
        sb.append(c)
      }
    }
    throw IllegalArgumentException("Unterminated string")
  }

  private fun parseNumber(): Number {
    val start = pos
    if (peek() == '-') pos++
    while (pos < input.length && input[pos] in '0'..'9') pos++
    if (pos < input.length && input[pos] == '.') {
      pos++
      while (pos < input.length && input[pos] in '0'..'9') pos++
      return input.substring(start, pos).toDouble()
    }
    return input.substring(start, pos).toLong()
  }

  private fun expect(ch: Char) {
    if (pos >= input.length || input[pos] != ch) {
      throw IllegalArgumentException("Expected '$ch' at $pos")
    }
    pos++
  }

  private fun expectLiteral(literal: String) {
    if (!input.startsWith(literal, pos)) {
      throw IllegalArgumentException("Expected '$literal' at $pos")
    }
    pos += literal.length
  }

  private fun peek(): Char =
    if (pos < input.length) input[pos] else '\u0000'

  private fun skipWhitespace() {
    while (pos < input.length && input[pos].isWhitespace()) pos++
  }
}
