package fmi.passwordvault.server;

public class ServerRunner  implements Runnable {
    private final PasswordVaultServer server;
    private static final String SERVER_THREAD_NAME = "Server Thread";

    public ServerRunner(PasswordVaultServer server) {
        this.server = server;
    }

    @Override
    public void run() {
        Thread.currentThread().setName(SERVER_THREAD_NAME);
        server.start();
    }
}
