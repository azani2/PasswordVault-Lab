package fmi.passwordvault.command;

public record Command(String username, String command, String[] args) {
}
