class InsufficientStockException extends Exception {
    private static final long serialVersionUID = 1L;

    InsufficientStockException(int available) {
        super("Insufficient stock. Available quantity: " + available + ".");
    }
}
