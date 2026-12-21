package designpatterns.architecture.servicelayer;

/**
 * Quem pede o cancelamento. O cliente só cancela pedido próprio; o atendente cancela qualquer um;
 * o estagiário do atendimento só consulta; o sistema (job, integrações) cancela qualquer um.
 */
public record Actor(String name, Role role) {

    public enum Role {
        CLIENTE("cliente"), ATENDENTE("atendente"), ESTAGIARIO("estagiário"), SISTEMA("sistema");

        private final String label;

        Role(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    public static final Actor SYSTEM = new Actor("sistema", Role.SISTEMA);

    public static Actor customer(String name) { return new Actor(name, Role.CLIENTE); }

    public static Actor support(String name) { return new Actor(name, Role.ATENDENTE); }

    public static Actor intern(String name) { return new Actor(name, Role.ESTAGIARIO); }

    @Override
    public String toString() {
        return name + " (" + role.label() + ")";
    }
}
