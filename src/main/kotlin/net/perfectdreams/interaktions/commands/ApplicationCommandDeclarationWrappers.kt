package net.perfectdreams.interaktions.commands

public interface ApplicationCommandDeclarationWrapper

public interface SlashCommandDeclarationWrapper {
    public fun command(): SlashCommandDeclarationBuilder
}

public interface UserCommandDeclarationWrapper : ApplicationCommandDeclarationWrapper {
    public fun command(): UserCommandDeclarationBuilder
}

public interface MessageCommandDeclarationWrapper : ApplicationCommandDeclarationWrapper {
    public fun command(): MessageCommandDeclarationBuilder
}