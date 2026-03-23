package fmi.passwordvault.command;

import java.util.Arrays;
import java.util.List;

public class CommandCreator {
    private static final Command invalidCommand = new Command("", "inv", new String[] {});
    public static Command newCommand(String clientInput) {
        List<String> tokens = Arrays.stream(clientInput.split(" ")).toList();
        if (tokens.size() < 2) {
            return invalidCommand;
        }
        String[] args = tokens.subList(2, tokens.size()).toArray(new String[0]);

        return new Command(tokens.getFirst().replace(System.lineSeparator(), ""),
                tokens.get(1).replace(System.lineSeparator(), ""),
                args);
    }
}
