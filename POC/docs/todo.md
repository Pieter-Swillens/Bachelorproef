## Email
- `EmailMessageId` value object does no validation. It also does not follow the rules of a real EmailMessageId
- Some kind of repositoryAssert using a RecursiveComparison?
- Expose meer uitleg over de email parsing fout naar eindgebruiker?
- Introduce BufferedEventPublisher to ensure correct order of `save/publish/presenter.success()`?
- Some kind of eventHandlerAssert - now `MockEventPublisher` is both a spy and a dispatcher


## Important
- RegistreerEmail ingests all types of files, even though the application only supports `.eml` and `.txt`
  - this should be checked in the domain and not in the `cli-adapter`


## The way how `EmailAard` is determined in the CLI-adapter is NOT robust...
Just checking if the path contains 'phishing' or 'legit' is just a quick and dirty solution (oops). Especially for the single email import, this should be done differently, by, for example, providing a `--label` argument in the command.

## Tribuo adapter should return nothing if fpr of cross validation < 3% (new response path)

## wiring bug in `Dependencies`
`MockGeefTrainingsDatasetService(datasetRepository)` returns a mock kenmerkenprofiel

## Tight coupling between aggregate and storage -> decouple through mapping
## Services such as `InMemoryGeefTrainingsDatasetService` take in repositories, giving them direct acces to aggregates which should not be possible.

## Evaluatie & beoordeling
- `AantalVerschillendeDomeinen` levert een `ExtractieResult.Gemeten` zonder bewijs. Draagt dit kenmerk bij aan een risicoscore, dan faalt de uitlegcontrole (`GEEN_CONCREET_BEWIJS`). Oplossing: dit kenmerk concreet bewijs laten aanleveren (bv. de lijst van afwijkende domeinen).
- `Risicomodel` onthoudt niet op welke dataset het getraind werd. `evalueer` gebruikt de evaluatieset van de meest recente dataset: na `mkdataset` met een andere seed zonder opnieuw te trainen lekt trainingsdata in de evaluatieset. Oplossing: `DatasetId` bewaren in `Risicomodel`.

## BEVINDINGEN
- Een kenmerk met een negatief gewicht dat `NietAfwijkend` is, draagt positief bij aan de score maar is niet 'vastgesteld' in de e-mail. De uitlegcontrole rapporteert dit als `KENMERK_NIET_VASTGESTELD`.
