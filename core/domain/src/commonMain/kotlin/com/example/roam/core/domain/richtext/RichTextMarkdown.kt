package com.example.roam.core.domain.richtext

/**
 * Renders a [RichTextDocument] as Markdown. Every block and mark the model supports has a Markdown
 * equivalent, so nothing is lost: headings, bulleted and numbered lists, bold and italic.
 */
fun RichTextDocument.toMarkdown(): String = blocks.joinToString("\n\n") { block ->
    when (block) {
        is RichTextBlock.Paragraph -> block.spans.toMarkdown()
        is RichTextBlock.Heading -> "#".repeat(block.level) + " " + block.spans.toMarkdown()
        is RichTextBlock.BulletedList -> block.items.joinToString("\n") { "- " + it.spans.toMarkdown() }
        is RichTextBlock.NumberedList -> block.items.mapIndexed { i, item -> "${i + 1}. " + item.spans.toMarkdown() }.joinToString("\n")
    }
}

private fun List<RichTextSpan>.toMarkdown(): String = joinToString("") { span ->
    var text = span.text
    if (RichTextMark.Bold in span.marks) text = "**$text**"
    if (RichTextMark.Italic in span.marks) text = "*$text*"
    text
}
