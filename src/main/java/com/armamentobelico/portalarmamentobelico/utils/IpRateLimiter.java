package com.armamentobelico.portalarmamentobelico.utils;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

public final class IpRateLimiter {

    public static final int MAX_IPS_RASTREADOS_PADRAO = 4096;
    private static final int MAX_TAMANHO_CHAVE = 64;

    private final Clock clock;
    private final int maxEnviosPorIp;
    private final Duration janela;
    private final int maxIpsRastreados;
    private final String mensagemLimite;
    private final ConcurrentHashMap<String, Deque<Instant>> enviosPorIp = new ConcurrentHashMap<>();
    private final AtomicInteger ipsAtivos = new AtomicInteger();
    private final AtomicReference<Instant> proximaLimpeza;

    public IpRateLimiter(
            Clock clock,
            int maxEnviosPorIp,
            Duration janela,
            int maxIpsRastreados,
            String mensagemLimite) {
        this.clock = Objects.requireNonNull(clock, "clock");
        this.maxEnviosPorIp = Math.max(1, maxEnviosPorIp);
        this.janela = (janela == null || janela.isZero() || janela.isNegative())
                ? Duration.ofMinutes(1)
                : janela;
        this.maxIpsRastreados = Math.max(1, maxIpsRastreados);
        this.mensagemLimite = Objects.requireNonNull(mensagemLimite, "mensagemLimite");
        this.proximaLimpeza = new AtomicReference<>(Instant.now(this.clock).plus(this.janela));
    }

    public void verificarERegistrar(String ipCliente) {
        String chave = normalizarChave(ipCliente);
        Instant agora = Instant.now(clock);
        Instant limiteJanela = agora.minus(janela);

        limparExpiradosPeriodicamente(agora, limiteJanela);
        if (!enviosPorIp.containsKey(chave) && ipsAtivos.get() >= maxIpsRastreados) {
            limparExpirados(limiteJanela);
        }

        boolean[] bloqueado = { false };
        enviosPorIp.compute(chave, (k, timestamps) -> {
            if (timestamps == null) {
                Deque<Instant> novoDeque = new ArrayDeque<>(maxEnviosPorIp);
                if (!reservarSlotIp()) {
                    bloqueado[0] = true;
                    return null;
                }
                novoDeque.addLast(agora);
                return novoDeque;
            }
            removerExpirados(timestamps, limiteJanela);
            if (timestamps.size() >= maxEnviosPorIp) {
                bloqueado[0] = true;
                return timestamps;
            }
            timestamps.addLast(agora);
            return timestamps;
        });

        if (bloqueado[0]) {
            throw new IllegalArgumentException(mensagemLimite);
        }
    }

    public void limpar() {
        for (String ip : enviosPorIp.keySet()) {
            enviosPorIp.computeIfPresent(ip, (k, timestamps) -> {
                ipsAtivos.decrementAndGet();
                return null;
            });
        }
        proximaLimpeza.set(Instant.now(clock).plus(janela));
    }

    public int quantidadeIpsRastreados() {
        return enviosPorIp.size();
    }

    private void limparExpiradosPeriodicamente(Instant agora, Instant limiteJanela) {
        Instant agendada = proximaLimpeza.get();
        if (!agora.isBefore(agendada) && proximaLimpeza.compareAndSet(agendada, agora.plus(janela))) {
            limparExpirados(limiteJanela);
        }
    }

    private void limparExpirados(Instant limiteJanela) {
        for (String ip : enviosPorIp.keySet()) {
            enviosPorIp.computeIfPresent(ip, (k, timestamps) -> {
                removerExpirados(timestamps, limiteJanela);
                if (timestamps.isEmpty()) {
                    ipsAtivos.decrementAndGet();
                    return null;
                }
                return timestamps;
            });
        }
    }

    private boolean reservarSlotIp() {
        while (true) {
            int atual = ipsAtivos.get();
            if (atual >= maxIpsRastreados) {
                return false;
            }
            if (ipsAtivos.compareAndSet(atual, atual + 1)) {
                return true;
            }
        }
    }

    private static void removerExpirados(Deque<Instant> timestamps, Instant limiteJanela) {
        while (!timestamps.isEmpty() && !timestamps.peekFirst().isAfter(limiteJanela)) {
            timestamps.pollFirst();
        }
    }

    private static String normalizarChave(String ipCliente) {
        if (ipCliente == null || ipCliente.isBlank()) {
            return "desconhecido";
        }
        String limpo = ipCliente.trim();
        return limpo.length() > MAX_TAMANHO_CHAVE ? limpo.substring(0, MAX_TAMANHO_CHAVE) : limpo;
    }
}
