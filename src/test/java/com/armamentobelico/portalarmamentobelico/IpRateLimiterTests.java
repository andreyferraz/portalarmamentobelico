package com.armamentobelico.portalarmamentobelico;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;

import com.armamentobelico.portalarmamentobelico.utils.IpRateLimiter;

class IpRateLimiterTests {

    private static final String MSG_LIMITE = "Limite temporário de envios atingido.";

    private static final class MutableClock extends Clock {
        private final AtomicReference<Instant> current;

        MutableClock(Instant initial) {
            this.current = new AtomicReference<>(initial);
        }

        void avancar(Duration duration) {
            current.updateAndGet(t -> t.plus(duration));
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return current.get();
        }
    }

    @Test
    void deveBloquearAoAtingirLimiteELiberarAposExpirarJanela() {
        MutableClock clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        IpRateLimiter limiter = new IpRateLimiter(clock, 3, Duration.ofMinutes(15), 100, MSG_LIMITE);

        limiter.verificarERegistrar("203.0.113.10");
        limiter.verificarERegistrar("203.0.113.10");
        limiter.verificarERegistrar("203.0.113.10");

        assertThatThrownBy(() -> limiter.verificarERegistrar("203.0.113.10"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(MSG_LIMITE);

        clock.avancar(Duration.ofMinutes(15));

        limiter.verificarERegistrar("203.0.113.10");
        assertThat(limiter.quantidadeIpsRastreados()).isEqualTo(1);
    }

    @Test
    void deveLimparIpsExpiradosParaEvitarVazamentoDeMemoria() {
        MutableClock clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        IpRateLimiter limiter = new IpRateLimiter(clock, 5, Duration.ofMinutes(15), 1000, MSG_LIMITE);

        for (int i = 0; i < 100; i++) {
            limiter.verificarERegistrar("198.51.100." + i);
        }
        assertThat(limiter.quantidadeIpsRastreados()).isEqualTo(100);

        clock.avancar(Duration.ofMinutes(15));

        limiter.verificarERegistrar("203.0.113.99");
        assertThat(limiter.quantidadeIpsRastreados()).isEqualTo(1);
    }

    @Test
    void deveRespeitarTetoRigidoDeIpsERecuperarAposJanela() {
        MutableClock clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        IpRateLimiter limiter = new IpRateLimiter(clock, 2, Duration.ofMinutes(15), 5, MSG_LIMITE);

        for (int i = 1; i <= 5; i++) {
            limiter.verificarERegistrar("198.51.100." + i);
        }
        assertThat(limiter.quantidadeIpsRastreados()).isEqualTo(5);

        // Novo IP com tabela saturada por IPs ativos deve falhar fechado (fail-closed)
        assertThatThrownBy(() -> limiter.verificarERegistrar("198.51.100.6"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(MSG_LIMITE);
        assertThat(limiter.quantidadeIpsRastreados()).isEqualTo(5);

        // IP já rastreado ainda pode usar sua cota restante
        limiter.verificarERegistrar("198.51.100.1");

        // Após expiração da janela, slots antigos são liberados e o novo IP é aceito
        clock.avancar(Duration.ofMinutes(15));
        limiter.verificarERegistrar("198.51.100.6");
        assertThat(limiter.quantidadeIpsRastreados()).isEqualTo(1);
    }

    @Test
    void deveManterTetoDeIpsSobAltaConcorrencia() throws Exception {
        MutableClock clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        int maxIps = 64;
        IpRateLimiter limiter = new IpRateLimiter(clock, 5, Duration.ofMinutes(15), maxIps, MSG_LIMITE);

        ExecutorService pool = Executors.newFixedThreadPool(32);
        try {
            List<Callable<Void>> tasks = new ArrayList<>();
            for (int t = 0; t < 32; t++) {
                final int threadId = t;
                tasks.add(() -> {
                    for (int i = 0; i < 60; i++) {
                        String ip = "10." + threadId + ".0." + i;
                        try {
                            limiter.verificarERegistrar(ip);
                        } catch (IllegalArgumentException ignored) {
                            // Bloqueio esperado quando teto é atingido
                        }
                    }
                    return null;
                });
            }
            for (Future<Void> f : pool.invokeAll(tasks)) {
                f.get();
            }
        } finally {
            pool.shutdownNow();
        }

        assertThat(limiter.quantidadeIpsRastreados()).isEqualTo(maxIps);
        limiter.limpar();
        assertThat(limiter.quantidadeIpsRastreados()).isZero();
    }
}
