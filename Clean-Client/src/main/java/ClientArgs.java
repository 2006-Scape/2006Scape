public final class ClientArgs {

    private ClientArgs() {}

    public static void apply(String[] args, Game game) {
        if (args == null || args.length == 0) {
            return;
        }
        for (int i = 0; i < args.length; i++) {
            if (args[i] == null) {
                continue;
            }
            String arg = args[i].trim().toLowerCase();
            switch (arg) {
                case "-dev":
                case "-local":
                case "-offline":
                    ClientSettings.SERVER_HOST = "localhost";
                    break;
                case "-s":
                case "-server":
                case "-ip":
                    if (i + 1 < args.length && args[i + 1] != null) {
                        ClientSettings.SERVER_HOST = args[++i];
                    }
                    break;
                case "-w":
                case "-world":
                    if (i + 1 < args.length && args[i + 1] != null) {
                        try {
                            ClientSettings.SERVER_WORLD = Integer.parseInt(args[++i]);
                        } catch (NumberFormatException ignored) {
                        }
                    }
                    break;
                case "-u":
                case "-user":
                case "-username":
                    if (i + 1 < args.length && args[i + 1] != null && game != null) {
                        game.username = args[++i];
                    }
                    break;
                case "-p":
                case "-pass":
                case "-password":
                    if (i + 1 < args.length && args[i + 1] != null && game != null) {
                        game.password = args[++i];
                    }
                    break;
            }
        }
    }
}
