package fmi.passwordvault.password;

public record Password(String site, String userId, String password) {
    private static final String SEPARATOR = ",";

    @Override
    public String toString() {
        return site +
                SEPARATOR +
                userId +
                SEPARATOR +
                password;
    }
}
