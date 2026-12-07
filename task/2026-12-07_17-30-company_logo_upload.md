# Envio do logo da empresa pelo painel

**Data de Criação:** 2026-12-07 17:30
**Agente:** Claude Code (Opus 5.5)
**Branch:** `dev` (operação curta)

## Objetivo
Em **Configurações › Empresa › Presença online**, o admin não digita mais o endereço do logo: ele
**envia a imagem**, que fica guardada no servidor da loja. Evita logos apontando para sites de terceiros.

Escopo definido pelo usuário: **somente o envio do logo no painel**. Loja e backend não são alterados.

## Arquivos
- `dashboard/src/components/company/CompanyLogoUpload.tsx` (novo): prévia, "Enviar logo", "Trocar", "Remover".
- `dashboard/src/components/company/CompanyLogoUpload.test.tsx` (novo).
- `dashboard/src/utils/companyLogo.ts` (novo): tipos aceitos, limite e validação (separado do componente por regra do lint).
- `dashboard/src/pages/settings/CompanySettingsPage.tsx`: troca o campo de texto pelo componente.
- `docs/spec/company-profile.md`: seção Dashboard.

## Especificação
1. Reaproveitar `MediaService.upload` (POST `/api/media`, `public=true`, galeria sem marca d'água).
2. Aceitar só PNG, JPEG e WebP (tipos aceitos pelo backend) de até 2 MB; validar antes de enviar,
   com mensagem clara.
3. Depois do envio, o endereço devolvido pelo servidor vai para `logoUrl` do formulário. O logo só
   é gravado quando o admin clica em "Salvar dados da empresa".
4. Estados: enviando (botão ocupado, `aria-busy`), erro (`role="alert"`), sem logo (texto explicando
   que os e-mails usam o logo padrão do site).
5. Logo já salvo antes da mudança aparece na prévia e pode ser trocado ou removido. Não há aviso
   de "endereço externo": o painel não sabe com segurança qual é o host do armazenamento (que pode
   ser um CDN diferente do endereço da API), e um aviso errado confundiria o admin.
6. "Remover" limpa o campo (os e-mails voltam ao logo padrão).
7. Alvos de 44px, mobile-first, sem estilos inline.

## Critérios de aceitação
- [x] Admin envia PNG/JPEG/WebP e vê a prévia; ao salvar, o logo fica na empresa.
- [x] Arquivo de outro tipo ou maior que 2 MB é recusado sem chamar o servidor.
- [x] Falha no envio mostra erro e mantém o logo anterior.
- [x] Não há mais campo para digitar o endereço do logo.
- [x] Typecheck e lint zerados; testes novos e existentes da tela verdes.
- [x] Spec atualizada.
- [ ] Conferência visual em 320px no navegador — pendente (usuário).

## Status
- [x] Concluído na `dev` (2026-12-07)
