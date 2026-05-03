
package com.atelie.ecommerce.application.service.marketing;

public class TestContent {
    public static void main(String[] args) {
        String content = "Olá! Seu Kit do Ateliê Filhos de Aruanda foi renovado com sucesso. "
							+ "Como presente, 2 novos cupons de 10% foram adicionados ao seu perfil!";
        boolean c1 = content.toLowerCase().contains("renov");
        boolean c2 = content.toLowerCase().contains("cupom");
        System.out.println("C1: " + c1);
        System.out.println("C2: " + c2);
    }
}
