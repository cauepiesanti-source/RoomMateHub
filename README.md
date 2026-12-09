# RoomMateHub

Aplicativo Android para proprietários publicarem imóveis e interessados consultarem anúncios e solicitarem contato. O proprietário decide sobre cada solicitação. O acesso ao contato tem prazo determinado.

| Diretório | Conteúdo |
|---|---|
| app/ | Android Kotlin, Jetpack Compose, navegação, biometria local e SDKs Firebase |
| functions/interest-requests/ | Callables, processamento da fila Brevo, limpeza periódica e testes Node.js |
| cloud-run/cleanup-unverified-accounts/ | Função HTTP privada de manutenção das contas por senha |
| infra/ | Inventário de referência, papéis IAM e cenários de emulador |
| docs/ | Arquitetura, operação, segurança e especificações funcionais |

## Desenvolvimento

Use Android Studio com SDK 36, JDK compatível com o Gradle Wrapper (por exemplo, JBR 21) e dispositivo ou emulador API 24 ou superior. A configuração do aplicativo Firebase fica em app/google-services.json. Para testar gravações, associe uma cópia de desenvolvimento a um projeto isolado. Execute da raiz no Windows:

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
```

Em Linux/macOS use ./gradlew. Para testar o backend use Node.js 22 e npm:

```sh
npm ci --prefix functions/interest-requests
npm test --prefix functions/interest-requests
node --test cloud-run/cleanup-unverified-accounts/expiry.test.js
```

Os testes unitários utilizam dados sintéticos e substituem o transporte de e-mail. Para testes integrados veja [Emuladores](infra/scripts/README.md). Para operar o ambiente consulte [Arquitetura](docs/architecture.md), [Implantação](docs/deployment.md), [Segurança](docs/security.md), [Solicitações](docs/interest-requests-spec.md) e [Exclusão de anúncios](docs/listing-deletion-validation.md).
