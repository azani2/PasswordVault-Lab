package fmi.passwordvault.command;

import fmi.passwordvault.storage.PasswordsRepository;
import fmi.passwordvault.storage.UsersRepository;
import fmi.passwordvault.user.User;
import fmi.passwordvault.user.UserId;

public class CommandExecutor {
    private static final String REGISTER = "register";
    private static final String LOGIN = "login";
    private static final String PASSWD = "passw";
    private static final String GET = "get-psw";
    private static final String LIST = "list";
    private static final String CHECK = "check";
    private static final String CHECK_DETAIL = "check-ex";
    private static final String LIST_COMPROMISED = "list-compromised";
    private static final String GENERATE_PASSWORD = "gen";
    private static final String CREDENTIALS_EXAMPLE = "pesho pepisPassword123";
    private static final String PASSWORD_EXAMPLE = "Facebook.com pepi@gmail.com PepisfbPassword123";
    private static final String GET_EXAMPLE = "Facebook.com jimmy12@gmail.com";

    private static final String INVALID_COMMAND_MESSAGE = "Invalid command." + System.lineSeparator();
    private static final String SOMETHING_WENT_WRONG_MESSAGE = "Something went wrong." + System.lineSeparator();
    private static final String INVALID_ARGS_COUNT_MESSAGE_FORMAT = 
            "Invalid count of arguments: \"%s\" expects %d arguments. Example: \"%s\"" + System.lineSeparator();
    private static final String USER_ALREADY_EXISTS_MESSAGE = "User with this username already exists."
            + System.lineSeparator();
    private static final String SUCCESSFUL_REGISTER_MESSAGE = "Registration successful!" + System.lineSeparator();
    private static final String SUCCESSFUL_LOGIN_MESSAGE = "Login successful!";
    private static final String INVALID_LOGIN_MESSAGE = "401 Invalid login credentials.";
    private static final String SAVE_PASSWORD_FAILURE_MESSAGE = "Failed to save password." + System.lineSeparator();
    private static final String SAVE_PASSWORD_SUCCESS_MESSAGE = "Saved password successfully." + System.lineSeparator();
    private static final String GET_PASSWORD_FAILURE_MESSAGE = "Failed to get password." + System.lineSeparator();
    private static final String LIST_PASSWORDS_FAILURE_MESSAGE = "Failed to list passwords."
            + System.lineSeparator();
    private static final String CHECK_FAILURE_MESSAGE = "Failed to check password fro compromisation."
            + System.lineSeparator();
    private static final String LIST_COMPROMISED_MESSAGE = "Failed to list compromised passwords."
            + System.lineSeparator();
    private UsersRepository usersRepository;
    private PasswordsRepository passwordsRepository;
    private UserId requestingUser;
    private Command currentCommand;

    public CommandExecutor(UsersRepository usersRepository, PasswordsRepository passwordsRepository) {
        this.usersRepository = usersRepository;
        this.passwordsRepository = passwordsRepository;
    }

    public String execute(Command cmd) {
        this.requestingUser = new UserId(cmd.username());
        this.currentCommand = cmd;
        try {
            return switch (cmd.command()) {
                case LOGIN -> login(cmd.args());
                case REGISTER -> register(cmd.args());
                case PASSWD -> updatePassword(cmd.args());
                case GET -> getPassword(cmd.args());
                case LIST -> listPasswords(cmd.args());
                case LIST_COMPROMISED -> listCompromised(cmd.args());
                case CHECK -> check(cmd.args());
                case CHECK_DETAIL -> checkExtended(cmd.args());
                default -> INVALID_COMMAND_MESSAGE;
            };
        } catch (Exception e) {
            e.printStackTrace();
            return SOMETHING_WENT_WRONG_MESSAGE;
        }
    }

    private String removeLineBreaks(String s) {
        return s.replace(System.lineSeparator(), "");
    }
    
    private String login(String[] args) {
        if (args.length != 2) {
            return String.format(INVALID_ARGS_COUNT_MESSAGE_FORMAT, LOGIN, 2, LOGIN + CREDENTIALS_EXAMPLE);
        }

        String password = removeLineBreaks(args[1]);
        if (usersRepository.hasUserWith(args[0], password.hashCode())) {
            return SUCCESSFUL_LOGIN_MESSAGE;
        }
        return INVALID_LOGIN_MESSAGE;
    }
    
    private String register(String[] args) {
        if (args.length != 2) {
            return String.format(INVALID_ARGS_COUNT_MESSAGE_FORMAT, REGISTER, 2, REGISTER + CREDENTIALS_EXAMPLE);
        }
        if (usersRepository.userExists(args[0])) {
            return USER_ALREADY_EXISTS_MESSAGE;
        }
        
        String password = removeLineBreaks(args[1]);
        try {
            usersRepository.addUser(new User(new UserId(args[0]), password.hashCode()));
        } catch (IllegalArgumentException e) {
            return e.getMessage();
        }
        
        if (usersRepository.userExists(args[0])) {
            return SUCCESSFUL_REGISTER_MESSAGE;
        }
        return SOMETHING_WENT_WRONG_MESSAGE;
    }

    private String updatePassword(String[] args) {
        if (args.length != 3) {
            return String.format(INVALID_ARGS_COUNT_MESSAGE_FORMAT, PASSWD, 3, PASSWD + PASSWORD_EXAMPLE);
        }
        String sitePassword = removeLineBreaks(args[2]);

        if (!passwordsRepository.addPassword(requestingUser, args[0], args[1], sitePassword)) {
            return SAVE_PASSWORD_FAILURE_MESSAGE;
        }

        return SAVE_PASSWORD_SUCCESS_MESSAGE;
    }

    private String getPassword(String[] args) {
        if (args.length != 2) {
            return String.format(INVALID_ARGS_COUNT_MESSAGE_FORMAT, GET, 3, GET + GET_EXAMPLE);
        }

        String siteUsername = removeLineBreaks(args[1]);
        String pswd = passwordsRepository.getPassword(requestingUser, args[0], siteUsername);
        if ( pswd != null && !pswd.isEmpty()) {
            return pswd + System.lineSeparator();
        } else return GET_PASSWORD_FAILURE_MESSAGE;
    }

    private String listPasswords(String[] args) {
        String result = passwordsRepository.listPasswords(requestingUser);
        if (result != null && !result.isEmpty()) {
            return result;
        }
        return LIST_PASSWORDS_FAILURE_MESSAGE;
    }

    private String check(String[] args) {
        if (args.length != 2) {
            return String.format(INVALID_ARGS_COUNT_MESSAGE_FORMAT, CHECK, 3, CHECK + GET_EXAMPLE);
        }

        String siteUsername = removeLineBreaks(args[1]);
        String result = passwordsRepository.checkPassword(requestingUser, args[0], siteUsername);
        if ( result != null && !result.isEmpty()) {
            return result + System.lineSeparator();
        } else return CHECK_FAILURE_MESSAGE;
    }

    private String listCompromised(String[] args) {
        String result = passwordsRepository.listBadPasswords(requestingUser);
        if (result == null || result.isEmpty()) {
            return LIST_COMPROMISED_MESSAGE;
        }
        return result;
    }

    private String checkExtended(String[] args) {
        if (args.length != 2) {
            return String.format(INVALID_ARGS_COUNT_MESSAGE_FORMAT, CHECK_DETAIL, 3, CHECK_DETAIL + GET_EXAMPLE);
        }

        String siteUsername = removeLineBreaks(args[1]);
        String result = passwordsRepository.checkPasswordExtended(requestingUser, args[0], siteUsername);

        if ( result != null && !result.isEmpty()) {
            return result + System.lineSeparator();
        } else return CHECK_FAILURE_MESSAGE;
    }
}
