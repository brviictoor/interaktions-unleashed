package net.perfectdreams.interaktions

public class ChunkedMessageBuilder {
    public var content: String = ""

    public fun styled(content: String, prefix: String) {
        this.content += (createStyledContent(content, prefix) + "\n")
    }
}
