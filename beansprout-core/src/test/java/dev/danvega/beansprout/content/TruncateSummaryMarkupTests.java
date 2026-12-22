package dev.danvega.beansprout.content;

import java.time.ZoneOffset;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TruncateSummaryMarkupTests {

	private static final String HEADER = "---\ntitle: Notes\ndate: 2026-11-16\n";

	private final PostParser parser = new PostParser(ZoneOffset.UTC);

	private String summary(String body) {
		return parser.parse(new MarkdownFile("notes.md", HEADER + "---\n" + body)).summary();
	}

	@Test
	@DisplayName("POSTS-19 table cells and rows keep their word boundaries before a marker")
	void table() {
		assertThat(summary("""
				| Name | Color |
				| --- | --- |
				| Rose | Red |

				<!-- truncate -->
				After.
				""")).isEqualTo("Name Color Rose Red");
	}

	@Test
	@DisplayName("POSTS-19 a marker inside a raw HTML block keeps the visible text before it")
	void htmlBlock() {
		assertThat(summary("<p>Before <!-- truncate --> after</p>")).isEqualTo("Before");
		assertThat(summary("""
				<div title="a > b <!-- truncate -->"><p>Roses &amp; <em>lilies</em>.</p><p>Blue<br>sky</p></div>

				<!-- truncate -->
				""")).isEqualTo("Roses & lilies. Blue sky");
	}

	@Test
	@DisplayName("POSTS-19 separate the terms and descriptions in an HTML definition list")
	void definitionList() {
		assertThat(summary("<dl><dt>Name</dt><dd>Rose</dd></dl>\n\n<!-- truncate -->"))
			.isEqualTo("Name Rose");
	}

	@Test
	@DisplayName("POSTS-19 a textarea shows marker text literally until its closing tag")
	void textarea() {
		assertThat(summary("One.\n\nTwo.\n\n<textarea><!-- truncate --></textarea>")).isEqualTo("One.");
		assertThat(summary("<textarea>A &amp; B <!-- truncate --></textarea>\n\nMore. <!-- truncate -->"))
			.isEqualTo("A & B <!-- truncate --> More.");
	}

	@Test
	@DisplayName("POSTS-19 HTML character references preserve spaces and cannot create a marker")
	void characterReferences() {
		assertThat(summary("<p>A&#32;B&nbsp;&copy; &lt;!-- truncate --&gt; C <!-- truncate --> D</p>"))
			.isEqualTo("A B © <!-- truncate --> C");
	}

	@Test
	@DisplayName("POSTS-10 a marker in a script string leaves the first paragraph as the fallback")
	void scriptString() {
		assertThat(summary("""
				One.

				Two.

				<script>const example = "<!-- truncate -->";</script>
				""")).isEqualTo("One.");
	}

	@Test
	@DisplayName("POSTS-10 an inline script cannot contribute text to the fallback paragraph")
	void inlineScript() {
		assertThat(summary("One <script>log('<!-- truncate -->')</script>two.\n\nThree."))
			.isEqualTo("One two.");
	}

	@Test
	@DisplayName("POSTS-19 skip script and style contents, then stop at the first real comment")
	void embeddedScripts() {
		assertThat(summary("""
				<div>One. <SCRIPT>if (a < b) log("<!-- truncate -->");</SCRIPT>
				<style>/* <!-- truncate --> */</style>Two. <!-- truncate --> Three.</div>
				""")).isEqualTo("One. Two.");
		assertThat(summary("One. <script>log('<!-- truncate -->')</script>Two. <!-- truncate --> Three."))
			.isEqualTo("One. Two.");
	}

	@Test
	@DisplayName("POSTS-19 markers inside code and attributes cannot hide a later real marker")
	void codeAndAttributes() {
		assertThat(summary("""
				One.

				<div title='<!-- truncate -->'>Two. <code>git status<!-- truncate --></code> Three.</div>

				<!-- truncate -->
				After.
				""")).isEqualTo("One. Two. git status Three.");
	}

	@Test
	@DisplayName("FM-1 a written description wins in full even when longer than 200 characters")
	void longDescription() {
		String description = "word ".repeat(40) + "Z";
		String text = HEADER + "description: " + description + "\n---\nBefore <!-- truncate --> after";
		assertThat(parser.parse(new MarkdownFile("notes.md", text)).summary()).isEqualTo(description);
	}

}
