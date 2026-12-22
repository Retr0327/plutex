package io.plutex.build

import com.diffplug.spotless.FormatterFunc
import com.diffplug.spotless.FormatterStep
import com.sun.source.tree.ClassTree
import com.sun.source.tree.Tree
import com.sun.source.tree.VariableTree
import com.sun.source.util.JavacTask
import com.sun.source.util.TreeScanner
import com.sun.source.util.Trees
import java.net.URI
import javax.lang.model.element.Modifier
import javax.tools.Diagnostic
import javax.tools.DiagnosticCollector
import javax.tools.JavaFileObject
import javax.tools.SimpleJavaFileObject
import javax.tools.ToolProvider

object FieldAnnotationFormatter {
    fun createStep(): FormatterStep =
        FormatterStep.create("fieldAnnotationsOnSeparateLines", 1) { _ ->
            FormatterFunc { source -> FieldAnnotationFormatter.format(source) }
        }

    fun format(source: String): String {
        if ('@' !in source) return source

        val compiler = ToolProvider.getSystemJavaCompiler()
        val diagnostics = DiagnosticCollector<JavaFileObject>()
        val input = object : SimpleJavaFileObject(URI.create("string:///Formatted.java"), JavaFileObject.Kind.SOURCE) {
            override fun getCharContent(ignoreEncodingErrors: Boolean): CharSequence = source
        }
        val lineBreaks = sortedMapOf<Int, String>(reverseOrder())
        compiler.getStandardFileManager(diagnostics, null, Charsets.UTF_8).use { files ->
            val task = compiler.getTask(null, files, diagnostics, listOf("-proc:none"), null, listOf(input)) as JavacTask
            val unit = task.parse().single()
            require(diagnostics.diagnostics.none { it.kind == Diagnostic.Kind.ERROR }) {
                "Cannot format field annotations: ${diagnostics.diagnostics}"
            }
            val positions = Trees.instance(task).sourcePositions
            object : TreeScanner<Void, Void>() {
                override fun visitClass(type: ClassTree, unused: Void?): Void? {
                    for (field in type.members.filterIsInstance<VariableTree>()) {
                        if (type.kind == Tree.Kind.RECORD && Modifier.STATIC !in field.modifiers.flags) continue

                        val start = positions.getStartPosition(unit, field).toInt()
                        val indent = source.substring(source.lastIndexOf('\n', start - 1) + 1, start)
                        if (indent.isNotBlank()) continue

                        for (annotation in field.modifiers.annotations) {
                            val end = positions.getEndPosition(unit, annotation).toInt()
                            val next = skipHorizontalSpace(source, end)
                            if (next >= source.length || source[next] == '\n') continue
                            if (source.startsWith("//", next) || source.startsWith("/*", next)) continue
                            lineBreaks[end] = "\n$indent"
                        }
                    }
                    return super.visitClass(type, unused)
                }
            }.scan(unit, null)
        }
        val result = StringBuilder(source)
        lineBreaks.forEach { (end, newline) -> result.replace(end, skipHorizontalSpace(source, end), newline) }
        return result.toString()
    }

    private fun skipHorizontalSpace(source: String, start: Int): Int {
        var end = start
        while (end < source.length && (source[end] == ' ' || source[end] == '\t')) end++
        return end
    }
}
