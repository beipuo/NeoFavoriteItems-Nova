package mycraft.yuyears.neofavoriteitems.client.ui.binding;


public record NfiValidationResult(boolean valid, String message) {
    private static final NfiValidationResult OK = new NfiValidationResult(true, "");

    public static NfiValidationResult ok() {
        return OK;
    }

    public static NfiValidationResult error(String message) {
        return new NfiValidationResult(false, message);
    }
}
