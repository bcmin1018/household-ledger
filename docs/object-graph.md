# household-ledger 객체 다이어그램

첫 버전은 핵심 기능만 만듭니다.

1. 토스 부부 통장 카드의 결제 알림을 읽어 폰에 저장
2. 대분류, 소분류 지정
3. 분류한 결제를 CSV 파일로 저장하거나 공유

부부 통장 카드 결제는 모두 생활비로 봅니다. 용돈 구분은 첫 버전에 넣지 않습니다.

```mermaid
classDiagram
  direction LR

  class PaymentNotificationListener {
    +onNotification()
  }
  class InboxScreen {
    +결제 목록
    +공유 버튼
  }

  class PaymentService {
    +collect(notification)
    +list() List~Payment~
    +classify(id, category)
    +listReadyToExport() List~Payment~
    +markSubmitted(ids)
  }

  class PaymentSource {
    <<interface>>
    +parse(notification) Payment?
  }
  class PaymentStore {
    <<interface>>
    +addIfAbsent(Payment) Boolean
    +update(Payment)
    +find(id) Payment?
    +findUnsubmitted() List~Payment~
  }
  class PaymentExporter {
    +save(List~Payment~, 저장 위치)
    +createShareFile(List~Payment~) 파일 주소
  }
  class PaymentCsv {
    +write(List~Payment~) String
  }

  class TossPaymentSource
  class PhonePaymentStore

  PaymentNotificationListener --> PaymentService
  InboxScreen --> PaymentService
  PaymentService --> "1..*" PaymentSource
  PaymentService --> PaymentStore
  InboxScreen --> PaymentExporter
  PaymentExporter --> PaymentCsv
  PaymentSource <|.. TossPaymentSource
  PaymentStore <|.. PhonePaymentStore
```

실선 화살표는 "사용한다", 점선과 빈 삼각형은 "인터페이스를 구현한다"는 뜻입니다.

## 결제 한 건

```mermaid
classDiagram
  direction LR
  class Payment {
    id
    paidAt 결제 시각
    merchant 가맹점
    amount 금액
    cardName 카드 이름
    category 대분류, 소분류
    submitted 공유 후 정리 여부
  }
```

- `TossPaymentSource`는 부부 통장 카드가 아닌 토스 알림은 저장하지 않습니다.
- 분류를 정한 결제만 CSV에 담습니다.
- 안드로이드는 공유가 끝났는지 알려 주지 않으므로, 사용자가 "정리하기"를 눌러야 목록에서 빠집니다.

## 다른 결제수단을 추가할 때

`PaymentSource`를 구현한 클래스를 하나 더 만들고, `LedgerApplication`에 그 객체와 읽을 앱 이름을 등록하면 됩니다. `PaymentService`와 화면, 저장, 공유는 바뀌지 않습니다.
