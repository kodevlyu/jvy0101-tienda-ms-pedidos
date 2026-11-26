package cl.duoc.mspedidos.event;

import cl.duoc.mspedidos.model.Pedido;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.sqs.SqsClient;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.UUID;

@Component
public class PedidoEventPublisher {

    private static final Logger log =
            LoggerFactory.getLogger(PedidoEventPublisher.class);

    private final ObjectProvider<SqsClient> sqsProvider;
    private final ObjectMapper objectMapper;
    private final boolean enabled;
    private final String queueUrl;

    public PedidoEventPublisher(
            ObjectProvider<SqsClient> sqsProvider,
            ObjectMapper objectMapper,
            @Value("${aws.sqs.enabled}") boolean enabled,
            @Value("${aws.sqs.queue-url}") String queueUrl) {

        this.sqsProvider = sqsProvider;
        this.objectMapper = objectMapper;
        this.enabled = enabled;
        this.queueUrl = queueUrl;

        if (enabled && queueUrl.isBlank()) {
            throw new IllegalArgumentException(
                    "SQS_QUEUE_URL es requerida");
        }
    }

    public void publicar(Pedido pedido) {

        if (!enabled) {
            return;
        }

        PedidoCreadoEvent evento = new PedidoCreadoEvent(
                UUID.randomUUID().toString(),
                "PEDIDO_CREADO",
                pedido.getId(),
                pedido.getTotal(),
                pedido.getEstado(),
                "ms-pedidos",
                Instant.now().toString()
        );

        try {
            String mensaje = objectMapper.writeValueAsString(evento);

            var respuesta = sqsProvider.getObject().sendMessage(request ->
                    request.queueUrl(queueUrl)
                            .messageBody(mensaje));

            log.info(
                    "Evento publicado: eventId={}, pedidoId={}, messageId={}",
                    evento.eventId(),
                    pedido.getId(),
                    respuesta.messageId()
            );

        } catch (Exception e) {
            log.error(
                    "Error publicando evento del pedido {}",
                    pedido.getId(), e
            );
        }
    }
}