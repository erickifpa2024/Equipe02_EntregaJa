
package br.edu.ifpa.entregaja;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import br.edu.ifpa.entregaja.compartilhado.RegraDeNegocioException;
import br.edu.ifpa.entregaja.pedido.dominio.Pedido;
import br.edu.ifpa.entregaja.pedido.dominio.StatusPedido;

class PedidoTest {

    @Test
    void cancelaPedidoNovo() {
        Pedido pedido = new Pedido("Erick", "Belem");

        pedido.cancelar();

        assertThat(pedido.getStatus()).isEqualTo(StatusPedido.CANCELADO);
    }

    @Test
    void recusaCancelarPedidoJaCancelado() {
        Pedido pedido = new Pedido("Erick", "Belem");

        pedido.cancelar();

        assertThatThrownBy(() -> pedido.cancelar())
                .isInstanceOf(RegraDeNegocioException.class);

        assertThat(pedido.getStatus()).isEqualTo(StatusPedido.CANCELADO);
    }
}
