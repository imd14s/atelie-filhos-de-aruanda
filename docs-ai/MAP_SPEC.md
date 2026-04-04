### Especificação de testes
Esse arquivo serve para documentar os testes que devem ser realizados no sistema. deve ser mantido atualizado.

### Tests do Projeto Backend

## Usuarios

[] usuario admin deve consegui realizar login corretamente com as credencias.
[] usuario admin deve falha ao tenta realizar login com senha incorreta.
[] usuario admin deve falha ao tenta realizar login com email incorreto.
[] usuario cliente deve consegui fazer login na loja com email e senha
[] usuario cliente deve consegui fazer login na loja com conta do google
[] usuario cliente deve consegui criar conta
[] usuario não pode consegui fazer multi chamada para burla o acesso.
[] usuario cliente não pode consegue fazer login no dashboard.
[] usuario admin e funcionario não pode consegui fazer login na loja
[] deve ser possivel usuario cliente logado editar as configurações de perfil.


## Produtos

[] um produto esta sendo criado com sucesso com todas as informações incluido fotos e video.
[] um produto criado com 3 variaveis com informações diferente.
[] deve ser possivel editar um produto e modificar qual é a variavel pai.
[] deve ser possivel editar uma variavel e adicionar uma nova foto ou video.
[] deve ser possivel editar uma variavel e subistituir uma foto ou video sendo capa ou não.
[] uma variavel de produto deve ter 1 foto capa.
[] um video não pode ser foto capa.
[] ao apagar uma foto capa a proximo foto vira capa.
[] uma variavel pode ser variavel pai.
[] não pode salvar variaveis nem produto sem imagens.
[] não pode salvar produtos e variaveis sem titulo, categoria, preco de venda, peso, altura, largura, comprimento.
[] sku deve ser gerada automaticamente pelo backend se deixado vazio.
[] uma variavel pode ser deletada.
[] um produto pode ser deletado.
[] verificar se é possivel exibir todos os produtos.
[] se é possivel busca por ID.
[] se é possivel busca por titulo.
[] se da erro ao busca por ID inexistente.
[] se da erro ao busca por titulo inexistente.

## Categoria produto.
[] criar catagoria de  produto com todas as informações.
[] editar uma categoria de produto mudando.
[] apagar uma categoria de produto.
[] busca por id de categoria de produto.
[] busca por nome de categoria de produto.
[] exibir todas as categorias de produtos.

## Envio de email.
[] validadar que é possivel salvar configurações de email com email e senha, nome de exibição, email para remetente, para envio de emails.
[] deve ser enviado email para o cliente quando ele criar uma conta para verificar email.
[] deve ser enviado email para o cliente quando ele realizar uma compra.
[] deve ser enviado email para o cliente quando pedido for cancelado.
[] deve ser enviado email para o cliente quando ele realizar um estorno.
[] deve ser enviado email para o cliente quando ele esquece a senha.
[] deve ser enviado email quando for trocado a senha.
[] deve ser enviado email quando usuario solicitar acesso ao newsletter.
[] deve ser enviado email quando pedido sair pra entrega.
[] deve ser enviado email quando pedido for entregue.
[] deve ser enviado email quando pedido for devolvido.
[] deve ser enviado email para usuarios cadastrado na newsletter quando um produto tiver preço reduzido.
[] deve ser enviado email para usuarios cadastrado na newsletter quando um produto voltar a estoque.
[] deve ser enviado email para usuario quando pagamento for recusado.
[] deve ser enviado email para usuario quando pagamento for aprovado.
[] deve ser enviado email para usuario quando o suporte responder.
[] deve ser enviado email quando uma campanha de email for criada.
[] deve ser possivel salvar as configuração da assinaturas de email.
[] deve ser possivel acessa as configurações de assinaturas de email.

## Cupons
[] deve ser possivel criar cupom com todos as informações, porem somente admin pode criar.
[] deve ser possivel deixa cupoms publicos e privados.
[] deve ser  possivel configurar cupom com valor minimo de compra.
[] deve ser  possivel configurar cupom com valor maximo de desconto.
[] deve ser  possivel configurar cupom com quantidade de uso.
[] deve ser  possivel configurar cupom com quantidade de uso por cliente.
[] um cupom tem que possibilitar a configuração de tempo de expiração.
[] um cupom deve ser possivel configurar para ser usado em produtos especificos.
[] um cupom deve ser possivel configurar se o cupom esta ligado a uma assinatura ou não.

## assinaturas
[] somente usuarios admin podem criar assinaturas.
[] as assinaturas devem possivel configurar preço, nome, descrição, imagens capa, selecionar produtos variaveis, tempo de renovação, descontos aplicados por cada periodo.
[] um usuario cliente pode criar assinaturas com produtos variantes pré-definida, onde ele pode selecionar uma quantidade definida pelo admin.
[] somente um admin pode modificar as configurações das assinaturas criadas pelo usuario cliente, como porcentagem de desconto no valor total, quantidade de produtos, tempo de renovação, produtos variantes.
[] um usuario cliente pode cancelar sua assinatura a qualquer momento.
[] um usuario cliente pode pausar sua assinatura a qualquer momento.
[] uma assinatura so pode ser renovada quando o cliente pagar o valor total da assinatura.
