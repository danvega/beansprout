package dev.danvega.beansprout.content;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

class TruncateSummaryEdgeTests {

    private static final ZoneId AMSTERDAM = ZoneId.of("Europe/Amsterdam");

    private final PostParser parser = new PostParser(AMSTERDAM);

    private Post parse(String path, String text) {
        return parser.parse(new MarkdownFile(path, text));
    }

    @Test
    @DisplayName("POSTS-19 the truncate comment counts inside nested markup, and only as a real comment")
    void nestedAndOnlyARealComment() {
        Post emphasis = parse("a.md", """
				---
				title: A
				date: 2026-11-16
				---
				**Before <!-- truncate --> after**
				""");
        Post quote = parse("b.md", """
				---
				title: B
				date: 2026-11-16
				---
				> Before <!-- truncate --> after

				Later.
				""");
        Post attribute = parse("c.md", """
				---
				title: C
				date: 2026-11-16
				---
				Before <span title="<!-- truncate -->">after</span>
				""");
        assertThat(emphasis.summary()).isEqualTo("Before");
        assertThat(quote.summary()).isEqualTo("Before");
        assertThat(attribute.summary()).isEqualTo("Before after");
    }

    @Test
    @DisplayName("POSTS-19 a truncate comment with nothing before it leaves the summary empty")
    void leadingCommentIsEmpty() {
        Post leading = parse("a.md", """
				---
				title: A
				date: 2026-11-16
				---
				<!-- truncate -->

				Spoiler.
				""");
        assertThat(leading.summary()).isEmpty();
    }

    @Test
    @DisplayName("POSTS-19 words before the truncate comment stay apart, in paragraphs and list items alike")
    void wordsStayApart() {
        Post list = parse("a.md", """
				---
				title: A
				date: 2026-11-16
				---
				- Red
				- Blue

				<!-- truncate -->
				""");
        Post two = parse("b.md", """
				---
				title: B
				date: 2026-11-16
				---
				One.

				Two.

				<!-- truncate -->
				""");
        Post chosen = parse("c.md", """
				---
				title: C
				date: 2026-11-16
				description: Chosen
				---
				One.

				Two.

				<!-- truncate -->
				""");
        assertThat(list.summary()).isEqualTo("Red Blue");
        assertThat(two.summary()).isEqualTo("One. Two.");
        assertThat(chosen.summary()).isEqualTo("Chosen");
    }

    @Test
    @DisplayName("POSTS-19 a truncate marker written in a code fence is not the comment")
    void fencedMarkerIsNotTheComment() {
        Post fenced = parse("a.md", """
				---
				title: A
				date: 2026-11-16
				---
				One.

				Two.

				```markdown
				<!-- truncate -->
				```
				""");
        assertThat(fenced.summary()).isEqualTo("One.");
    }

    @Test
    @DisplayName("POSTS-19 the summary is cut at a word even when one word crosses the limit")
    void cutAtAWordNotThroughIt() {
        Post longWord = parse("a.md", "---\ntitle: A\ndate: 2026-11-16\n---\n"
                + "x".repeat(197) + " " + "y".repeat(30) + "\n\n<!-- truncate -->\n\nAfter.\n");
        assertThat(longWord.summary()).isEqualTo("x".repeat(197) + "…");
    }

}
