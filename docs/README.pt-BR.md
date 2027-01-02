# Secure Folder Bridge

[![GitHub stars](https://img.shields.io/github/stars/OneUI-Mods/secure-folder-bridge?style=flat-square&color=e0a500)](https://github.com/OneUI-Mods/secure-folder-bridge/stargazers)
[![GitHub release downloads](https://img.shields.io/github/downloads/OneUI-Mods/secure-folder-bridge/total?style=flat-square&color=007ec6)](https://github.com/OneUI-Mods/secure-folder-bridge/releases)
[![GitHub release](https://img.shields.io/github/v/release/OneUI-Mods/secure-folder-bridge?style=flat-square&color=2da44e)](https://github.com/OneUI-Mods/secure-folder-bridge/releases/latest)

[日本語](../README.md) · [English](../README.en.md) · [한국어](README.ko.md) · [简体中文](README.zh-CN.md) · [繁體中文](README.zh-TW.md) · [Русский](README.ru.md) · Português (Brasil) · [Bahasa Indonesia](README.id.md) · [Türkçe](README.tr.md) · [Español](README.es.md)

A instalação requer Android 17 (API 37) ou superior.

Aplicativo com root para dispositivos Galaxy que expõe os arquivos compartilhados da Pasta Segura (Secure Folder) como pastas comuns nos gerenciadores de arquivos do perfil principal e do perfil de trabalho. Conecta **Armazenamento interno / SecureFolder** ao armazenamento compartilhado original sem copiar arquivos.

## Interface e configurações

O app usa componentes Material 3 e acompanha o tema claro ou escuro do sistema. Em dispositivos compatíveis com Material 3 Dynamic Color, a chave **Material You** (ativada por padrão) adapta as cores ao papel de parede; quando desativada ou indisponível, usa o tema azul padrão.

O cartão superior exibe o status da conexão e o modo de leitura/gravação, e cada perfil permite copiar o caminho da pasta. Enquanto conectado, o destino, o modo de acesso e as regras de bloqueio ficam travados; detalhes de erro aparecem em um cartão separado.

No menu superior direito, **Licenças de código aberto** abre uma lista em tela cheia com busca e cópia do texto completo das licenças do app e das bibliotecas.

## Idiomas suportados

A interface oferece suporte a **12 idiomas** (os 10 idiomas padrão mais alemão e francês):

- English (`en`), 日本語 (`ja`), 한국어 (`ko`), 简体中文 (`zh-CN`), 繁體中文 (`zh-TW`), Русский (`ru`), Português (Brasil) (`pt-BR`), Bahasa Indonesia (`id`), Türkçe (`tr`), Español (`es`), Deutsch (`de`) e Français (`fr`).

Por padrão segue o idioma do dispositivo. Selecione **Idioma** no menu superior direito — ou acesse **Configurações → Aplicativos → Secure Folder Bridge → Idioma** — para definir apenas o idioma deste app.

## Como usar

1. Instale o app pelo [OneUI Mods Manager](https://github.com/OneUI-Mods/OneUIModsManager) ou [GitHub Releases](https://github.com/OneUI-Mods/secure-folder-bridge/releases/latest) e conceda acesso root no KernelSU.
2. Ative **Conectar pasta**. Se a Pasta Segura precisar ser desbloqueada, o app aguarda em segundo plano sem abrir a tela de desbloqueio por padrão; toque na notificação de espera ou abra a Pasta Segura diretamente para concluir a conexão.
3. Abra **Armazenamento interno / SecureFolder** no Meus Arquivos da Samsung ou em outro gerenciador de arquivos.

Adicione o bloco **Conexão de pasta** nas Configurações Rápidas para conectar ou cancelar/desconectar com um toque. Toque em **Permitir notificações** para receber lembretes de desbloqueio em conexões automáticas e pelo bloco.

## Comportamento de bloqueio e conexão automática

**Por padrão, apps com acesso ao armazenamento compartilhado continuam podendo abrir os arquivos originais mesmo após apagar a tela ou bloquear novamente o aparelho ou a Pasta Segura.** Desconecte para interromper o compartilhamento.

- **Conexão rápida (ativada por padrão)**: após desbloquear a Pasta Segura uma vez depois de reiniciar, permite reconectar imediatamente enquanto o armazenamento permanecer descriptografado, mesmo se ela bloquear de novo. Desative para desconectar ao bloquear a Pasta Segura.
- **Manter conectado com a tela desligada (ativada por padrão)**: mantém o compartilhamento com a tela apagada ou bloqueada, reduzindo a frequência de verificação em segundo plano para economizar energia. Desative esta opção e a Conexão rápida para o comportamento estrito.
- **Confirmar antes de conectar (desativada por padrão)**: exibe confirmação ao conectar pelo app (o bloco sempre conecta em um toque).
- **Abrir tela de desbloqueio automaticamente (desativada por padrão)**: abre a tela de desbloqueio da Pasta Segura apenas quando necessário ao iniciar pelo app ou bloco.
- **Conectar após inicialização (ativada por padrão)**: tenta conectar uma vez após o primeiro desbloqueio do aparelho e aguarda com notificação se necessário.

## Destinos e acesso aos arquivos

**Mostrar no perfil de trabalho** vem ativado por padrão e cria `SecureFolder` no armazenamento interno do usuário principal (0) e do perfil de trabalho (10), ambos apontando para os mesmos arquivos originais. Sem perfil de trabalho, apenas o principal opera.

O padrão é **leitura e gravação**; alterações afetam diretamente os originais na Pasta Segura. Ative **Somente leitura** antes de conectar caso deseje impedir modificações.

## Escopo suportado

- APK exclusivo para `arm64-v8a`; `minSdk` e `targetSdk` são 37.
- A build de release usa R8 para reduzir código e recursos, mantendo apenas os 12 idiomas acima.
- Requer KernelSU com root e acesso ao mount namespace global.
- Voltado para dispositivos Galaxy em que a Pasta Segura opera como usuário 150 (testado no Galaxy S26 Ultra / Android 17).
- Conecta apenas armazenamento compartilhado (fotos, Downloads etc.), excluindo dados internos privados de apps. Caminhos: `/storage/emulated/0/SecureFolder` e `/storage/emulated/10/SecureFolder`.
- O modo somente leitura usa as APIs detached-mount do Linux; se indisponíveis, falha explicitamente sem jamais recuar silenciosamente para leitura/gravação.

Enquanto conectado, apps com acesso ao armazenamento compartilhado nos perfis ativos enxergam os arquivos. Desconectar bloqueia novos acessos sem apagar arquivos já abertos, miniaturas ou cópias. O app não altera credenciais, bloqueio de tela, criptografia, permissões originais nem políticas SELinux.

## Verificação e licença

Consulte a [documentação de desenvolvimento](development.md) e o [ambiente de build](build-environment.md) para detalhes de código, build e testes.

Distribuído sob a [MIT License](../LICENSE). Veja [NOTICE](../NOTICE) para detalhes das dependências.

## Apoie o desenvolvimento

Se este projeto é útil para você, considere apoiar meu trabalho pelo [GitHub Sponsors](https://github.com/sponsors/ryuya0124).

[![Apoie o desenvolvimento](https://img.shields.io/badge/Sponsor-EA4AAA?style=for-the-badge&logo=githubsponsors&logoColor=white)](https://github.com/sponsors/ryuya0124)
