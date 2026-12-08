# Swagger и Postman

[Открыть документацию RentingService API в Postman](https://documenter.getpostman.com/view/41969215/2sBYPxzqag)

В коллекции Postman собраны запросы к API, примеры ответов и сквозной сценарий от имени владельца и гостя.

| API | Что можно проверить |
|---|---|
| [Пользователи и авторизация](user.md) | Регистрация, JWT и профиль |
| [Объявления](listing.md) | Поиск, цены и фото |
| [Бронирования и оплата](booking.md) | Бронь, её статус и попытки оплаты |
| [Аренда и чаты](communication.md) | Заявки и переписка |

Swagger на этих страницах показывает сохранённые спецификации OpenAPI. Чтобы отправить запрос, откройте [Swagger облачного стенда](http://84.201.128.186/docs/) или один из [локальных интерфейсов Swagger](../getting-started.md). Для сквозного сценария используйте Postman.

Чтобы перенести запросы в свой Postman, импортируйте JSON коллекции и нужного окружения из [каталога `postman/` в репозитории](https://github.com/Karina534/RentingService/tree/deploy/postman). Для локальных тестов выберите `RentingService Local` и запустите всю папку «Сквозные сценарии» через Collection Runner.
