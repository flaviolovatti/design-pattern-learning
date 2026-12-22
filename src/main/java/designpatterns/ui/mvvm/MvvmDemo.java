package designpatterns.ui.mvvm;

import static designpatterns.common.Console.say;
import static designpatterns.common.Console.title;

import designpatterns.ui.mvvm.after.CarrinhoPresenter;
import designpatterns.ui.mvvm.before.TelaCarrinhoLegada;
import designpatterns.ui.mvvm.modern.CarrinhoViewModel;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Demo de MVP e MVVM com um carrinho de compras e duas regiões de tela, em 4 cenários.
 * Acompanhe a saída junto com docs/ui/56-mvvm.html.
 */
public class MvvmDemo {

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_before();
        scenario2_presenter();
        scenario3_viewModel();
        scenario4_testWithoutUi();
    }

    static void scenario1_before() {
        title("Cenário 1 — Antes: a tela calcula e esquece de atualizar a outra região");
        var tela = new TelaCarrinhoLegada();
        tela.aoMudarQuantidade(3);
        say("principal: %s", tela.textoTotal);
        say("mini:      %s   ← parou em 1 item", tela.textoMini);
        tela.aoAplicarCupom("BEMVINDO");
        say("depois do cupom: %s | %s", tela.textoTotal, tela.textoMini);
        say("a regra do desconto mora na tela: para testá-la é preciso uma tela, e o outro canal de venda a reescreve.");
    }

    static void scenario2_presenter() {
        title("Cenário 2 — MVP: o Presenter decide, a Tela só mostra");
        List<String> log = new ArrayList<>();
        var presenter = new CarrinhoPresenter(new CarrinhoPresenter.Tela() {
            public void mostrarTotal(String t) {
                log.add("total=" + t);
            }

            public void mostrarMini(String t) {
                log.add("mini=" + t);
            }

            public void mostrarErro(String t) {
                log.add("erro=" + t);
            }
        });
        presenter.aoMudarQuantidade(3);
        presenter.aoAplicarCupom("INVENTADO");
        presenter.aoAplicarCupom("FRETE5");
        log.forEach(l -> say("%s", l));
        say("a Tela foi trocada por uma lista: o fluxo inteiro foi verificado sem nenhuma interface gráfica.");
    }

    static void scenario3_viewModel() {
        title("Cenário 3 — MVVM: um estado imutável, várias telas inscritas");
        var vm = new CarrinhoViewModel();
        vm.observar(e -> say("[principal] %s", CarrinhoViewModel.principal(e)));
        vm.observar(e -> say("[mini]      %s", CarrinhoViewModel.mini(e)));
        say("— o usuário muda a quantidade para 3 —");
        vm.mudarQuantidade(3);
        say("— o usuário digita um cupom inválido —");
        vm.aplicarCupom("INVENTADO");
        say("— o usuário aplica BEMVINDO —");
        vm.aplicarCupom("BEMVINDO");
    }

    static void scenario4_testWithoutUi() {
        title("Cenário 4 — O estado é um valor: testar vira comparar records");
        var vm = new CarrinhoViewModel();
        List<CarrinhoViewModel.Estado> historico = new ArrayList<>();
        vm.observar(historico::add);
        vm.mudarQuantidade(2);
        vm.aplicarCupom("FRETE5");
        say("estados emitidos: %d", historico.size());
        var ultimo = historico.get(historico.size() - 1);
        say("último: %s", ultimo);
        say("total esperado 2 × 25,00 − 5,00 = %s → %s", "R$ 45,00", ultimo.total() == 4_500 ? "✓" : "✗");
    }
}
