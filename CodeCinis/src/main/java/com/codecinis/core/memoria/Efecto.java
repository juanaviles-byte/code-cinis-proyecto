package com.codecinis.core.memoria;

import java.util.UUID;

/** La marca de que una regla ya hizo lo suyo por ese hecho y para ese alguien. Se pone antes de dar nada: asi no se da dos veces. */
public record Efecto(String regla, long hecho, UUID para) { }
