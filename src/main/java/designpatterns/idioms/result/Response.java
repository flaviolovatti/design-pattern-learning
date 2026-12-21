package designpatterns.idioms.result;

/** A resposta HTTP que o app recebe: status e a mensagem que o cliente lê. */
public record Response(int status, String body) {

    public boolean serverError() {
        return status >= 500;
    }

    @Override
    public String toString() {
        return status + " " + body;
    }
}
