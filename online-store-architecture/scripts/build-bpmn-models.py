#!/usr/bin/env python3
"""One model specification -> draw.io BPMN stencils and BPMN 2.0 XML/DI."""
from pathlib import Path
import json, xml.etree.ElementTree as E

ROOT=Path(__file__).resolve().parents[1]
OUT=ROOT/'docs/diagrams/bpmn'
B='http://www.omg.org/spec/BPMN/20100524/MODEL'
DI='http://www.omg.org/spec/BPMN/20100524/DI'
DC='http://www.omg.org/spec/DD/20100524/DC'
DD='http://www.omg.org/spec/DD/20100524/DI'
XSI='http://www.w3.org/2001/XMLSchema-instance'
for k,v in [('bpmn',B),('bpmndi',DI),('dc',DC),('di',DD),('xsi',XSI)]:E.register_namespace(k,v)
def tag(s):return '{'+B+'}'+s
MODELS={}
class Model:
 def __init__(self,key,title,rows=6,actors=('ms',),note=''):
  self.key=key;self.title=title;self.rows=rows;self.actors=list(actors);self.note=note;self.nodes=[];self.edges=[];self.messages=[];MODELS[key]=self
 def n(self,id,label,kind,col,row,**kw):
  self.nodes.append(dict(id=self.key+'_'+id,label=label,kind=kind,col=col,row=row,**kw));return self
 def f(self,a,b,label='',default=False):
  self.edges.append(dict(id=self.key+'_Flow_'+str(len(self.edges)+1),source=self.key+'_'+a,target=self.key+'_'+b,label=label,default=default));return self
 def msg(self,node,actor,direction='out',label='Запрос / ответ'):
  self.messages.append(dict(id=self.key+'_MessageFlow_'+str(len(self.messages)+1),node=self.key+'_'+node,actor=actor,direction=direction,label=label));return self
 def failure(self,activity,target,id='err'):
  n=next(n for n in self.nodes if n['id']==self.key+'_'+activity)
  self.n(id,'Ошибка', 'boundary_error',n['col'],n['row'],attached=self.key+'_'+activity).f(id,target);return self
 def incident(self,activity,col,row):
  n=next(n for n in self.nodes if n['id']==self.key+'_'+activity)
  self.n('sla','Ожидание >5 мин','boundary_timer',n['col'],n['row'],attached=self.key+'_'+activity,duration='PT5M',interrupting=False)
  self.n('sla_incident','Записать инцидент','service',col,row).n('sla_end','Инцидент учтён','end',col+1,row).f('sla','sla_incident').f('sla_incident','sla_end');return self

m=Model('external-operation','SP-01. Устойчивая внешняя операция',7,('provider',),
 'Одна сохранённая операция; provider, id и body неизменны. UNKNOWN сначала сверяется. Fencing защищает локальную запись, не отменяет ушедший HTTP. Ответ с ошибкой классифицируется до повтора.')
m.n('start','Сохранённая работа','start',0,0).n('claim','Получить lease / fencing','service',1,0).n('known','Нужна сверка?','xor',2,0)
m.n('send','Отправить прежнюю команду','send',3,0).n('receive','Проверить ответ','receive',4,0)
m.n('timeout','10 секунд','boundary_timer',4,0,attached=m.key+'_receive',duration='PT10S',interrupting=True)
m.n('unknown','Сохранить UNKNOWN','service',4,1).n('lookup','Выяснить прежний исход','service',3,1)
m.n('result','Каков результат?','xor',2,2).n('commit','Проверить fencing; сохранить','service',1,2).n('ok','CONFIRMED','end',0,2)
m.n('reject','Доказанный отказ','error_end',2,3).n('age','Ожидание >5 мин?','xor',3,3).n('incident','Зарегистрировать инцидент','service',4,3)
m.n('pause','Backoff / срок 429','timer',3,4,duration='${persistedRetryDelay}').n('review','Нужен оператор?','xor',2,5).n('human','Разрешить неоднозначность','user',1,5)
m.n('check','Сохранить NEEDS_REVIEW','service',0,5)
m.f('start','claim').f('claim','known').f('known','lookup','Да').f('known','send','Нет',True).f('send','receive').f('receive','result').f('timeout','unknown').f('unknown','lookup').f('lookup','result')
m.f('result','commit','Успех').f('commit','ok').f('result','reject','Отказ без эффекта').f('result','age','Не установлен',True).f('age','incident','Да').f('age','pause','Нет',True).f('incident','pause').f('pause','review').f('review','lookup','Нет',True).f('review','check','Да').f('check','human').f('human','lookup')
m.msg('send','provider','out','Команда с прежним id').msg('receive','provider','in','Ответ').msg('lookup','provider','out','GET результата').msg('lookup','provider','in','Проверенные факты')

m=Model('quote-validation','SP-02. Проверка предложения',5,('ms',),
 'Чтения выполняются параллельно в пределах общей квоты. N позиций цены — последовательный multi-instance; резерв не создаётся. Результат включает один склад, цену и время наблюдения.')
m.n('start','Запрос проверки','start',0,0).n('fork','Запустить проверки','parallel',1,0)
m.n('prices','Актуальная цена каждой позиции','call',2,0,called='external-operation',multi='sequential',cardinality='${basketLineCount}')
m.n('stock','Свежий freeStock по складам','call',1,1,called='external-operation').n('join','Дождаться обоих','parallel',2,1)
m.n('rules','Проверить ассортимент и склад','rule',3,1).n('valid','Условия пригодны?','xor',3,2)
m.n('ready','Предложение проверено','end',4,2).n('reject','Цена / наличие недопустимы','error_end',2,3)
m.f('start','fork').f('fork','prices').f('fork','stock').f('prices','join').f('stock','join').f('join','rules').f('rules','valid').f('valid','ready','Да').f('valid','reject','Нет',True)
m.failure('prices','reject','prices_error').failure('stock','reject','stock_error').msg('prices','ms','out','GET product / variant').msg('stock','ms','out','GET bystore/current')

m=Model('catalog-sync','BP-01. Синхронизация каталога',6,('ms',),
 'Инкремент каждые 4 мин, overlap 2 мин; полный запуск каждые 23 ч, успешное покрытие ≤24 ч. Ошибка не продвигает checkpoint. Архив не удаляет снимки заказов; изображения загружаются отдельно.')
m.n('timer','Цикл 4 минуты','timer_start',0,0,cycle='R/PT4M').n('hook','Сигнал / ручной запуск','message_start',0,1)
m.n('lease','Захватить поток и курсор','service',1,0).n('mode','Нужен полный обход?','xor',2,0)
m.n('full','Все группы, product, variant','rule',3,0).n('delta','updated с overlap 2 мин','rule',2,1).n('merge','Объединить режим','xor',3,1)
m.n('read','Прочитать следующую страницу','call',4,1,called='external-operation').n('apply','Upsert; архив скрыть','service',4,2).n('more','Есть следующая страница?','xor',3,2)
m.n('checkpoint','Зафиксировать покрытие','service',2,3).n('images','Поставить обновление изображений','service',1,3).n('ok','Каталог актуализирован','end',0,3)
m.n('keep','Сохранить прежний checkpoint','service',4,4).n('wait','Backoff / срок 429','timer',3,4,duration='${persistedRetryDelay}').n('review','Исправить причину отказа','user',2,4)
m.f('timer','lease').f('hook','lease').f('lease','mode').f('mode','full','Первый / >23 ч').f('mode','delta','Инкремент',True).f('full','merge').f('delta','merge').f('merge','read').f('read','apply').f('apply','more').f('more','read','Да').f('more','checkpoint','Нет',True).f('checkpoint','images').f('images','ok')
m.failure('read','keep').f('keep','review').f('review','wait').f('wait','read').msg('read','ms','out','Справочники / страницы').msg('read','ms','in','Проверенные данные')

m=Model('stock-sync','BP-02. Синхронизация остатков',6,('ms',),
 'bystore/current: stock, reserve, inTransit, freeStock; один stockType на запрос, все 5 складов. Не дельта. Null/отсутствие доказательства не ноль. Gate не снимается фоновым отчётом.')
m.n('timer','Цикл 4 минуты','timer_start',0,0,cycle='R/PT4M').n('hook','stock-webhook / ручной запуск','message_start',0,1)
m.n('lease','Захватить поток','service',1,0).n('mode','Полный отчёт?','xor',2,0).n('full','Без changedSince; zeroLines','rule',3,0)
m.n('delta','changedSince с overlap 2 мин','rule',2,1).n('merge','Выбрать окно','xor',3,1)
m.n('read','Прочитать четыре stockType','call',4,1,called='external-operation',multi='sequential',cardinality='4')
m.n('quality','Есть null / незавершённость?','xor',4,2).n('unknown','Сохранить неизвестность; запретить продажу','service',3,2).n('pause','Пауза пересчёта','timer',2,2,duration='${persistedRetryDelay}')
m.n('apply','Заменить проверенные значения','service',4,3).n('cursor','Сохранить checkpoint','service',3,3).n('ok','Покрытие подтверждено','end',2,3)
m.n('keep','Не продвигать cursor','service',4,4).n('review','Разрешить отказ / инцидент','user',3,4)
m.f('timer','lease').f('hook','lease').f('lease','mode').f('mode','full','Первый / окно >24 ч').f('mode','delta','Нет',True).f('full','merge').f('delta','merge').f('merge','read').f('read','quality').f('quality','unknown','Да').f('unknown','pause').f('pause','read').f('quality','apply','Нет',True).f('apply','cursor').f('cursor','ok')
m.failure('read','keep').f('keep','review').f('review','pause').msg('read','ms','out','4 GET bystore/current').msg('read','ms','in','Текущие показатели')

m=Model('checkout','BP-03. Оформление заказа',7,('buyer','ms'),
 'Жизненный цикл quote и отдельной команды POST /orders. 202 после долговечного приёма; quote READY действует 5 мин. Snapshot RUB неизменяем. Оплата открывается только после проверенного резерва.')
m.n('start','Запрос расчёта','message_start',0,0).n('key','Проверить доступ, ключ и корзину','rule',1,0).n('repeat','Повтор принятой команды?','xor',2,0)
m.n('old','Вернуть прежнюю operation','send',3,0).n('oldend','Исходный результат','end',4,0)
m.n('quote','Проверить цену и наличие','call',2,1,called='quote-validation').n('offer','Показать READY quote','send',3,1).n('accept','Получить quoteId покупателя','receive',4,1)
m.n('expiry','5 минут','boundary_timer',4,1,attached=m.key+'_accept',duration='PT5M',interrupting=True).n('expired','Quote истёк; заказа нет','end',4,2)
m.n('verify','Проверить версию и однократность','rule',3,2).n('valid','Quote ещё действителен?','xor',2,2).n('save','Commit заказа, снимков, outbox','service',2,3)
m.n('reserve','Создать и проверить резерв','call',3,3,called='reservation').n('openpay','Открыть оплату','send',4,3).n('ok','RESERVED / UNPAID','end',4,4)
m.n('reject','Сохранить отказ; корзину оставить','service',1,2).n('bad','Нужен новый расчёт','end',0,2)
m.f('start','key').f('key','repeat').f('repeat','old','Да').f('old','oldend').f('repeat','quote','Нет',True).f('quote','offer').f('offer','accept').f('accept','verify').f('expiry','expired').f('verify','valid').f('valid','save','Да').f('valid','reject','Нет',True).f('save','reserve').f('reserve','openpay').f('openpay','ok').f('reject','bad')
m.failure('quote','reject','quote_error').failure('reserve','reject','reserve_error').incident('reserve',2,5)
m.msg('start','buyer','in','Запрос').msg('offer','buyer','out','Quote / новая цена').msg('accept','buyer','in','POST orders с quoteId').msg('reserve','ms','out','customerorder / reserve')

m=Model('reservation','BP-05. Резервирование',6,('ms',),
 'Один склад на заказ; lock → durable gate → commit → HTTP. Lease не снимает gate. Доказанный отказ без эффекта допускает освобождение; UNKNOWN остаётся в SP-01. Срок оплаты хранится для BP-07.')
m.n('start','Принятый заказ','start',0,0).n('locks','Lock заказа и stock; gate','service',1,0).n('check','Повторно проверить условия','call',2,0,called='quote-validation').n('same','Условия совпадают со снимком?','xor',3,0)
m.n('intent','Сохранить syncId и frozen body','service',4,0).n('create','Создать customerorder с reserve','call',4,1,called='external-operation').n('read','Проверить документ и остаток','call',3,1,called='external-operation')
m.n('valid','Резерв подтверждён?','xor',2,1).n('active','Записать ACTIVE; deadline 15 мин','service',1,2).n('ok','Резерв подтверждён','end',0,2)
m.n('reconcile','Сохранить конфликт и gate','service',2,3).n('admin','Разрешить конфликт','user',3,3).n('release','Освободить доказанно неиспользованный gate','service',2,4).n('reject','Резерв не принят','error_end',1,4)
m.f('start','locks').f('locks','check').f('check','same').f('same','intent','Да').f('same','release','Цена / склад изменились',True).f('intent','create').f('create','read').f('read','valid').f('valid','active','Да').f('active','ok').f('valid','reconcile','Конфликт',True).f('reconcile','admin').f('admin','read').f('release','reject')
m.failure('check','release','check_error').failure('create','release','create_error').failure('read','reconcile','read_error').incident('create',0,5)
m.msg('create','ms','out','POST customerorder').msg('read','ms','out','GET документа / stock').msg('read','ms','in','Проверенный резерв')

m=Model('payment','BP-04. Оплата',7,('buyer','payment','ms'),
 'Одна активная оплата; сумма только из снимка RUB. Подтверждённые деньги сохраняются независимо от paymentin. Late success при отмене компенсируется через BP-07. Нет доверия browser callback.')
m.n('start','Запрос оплаты','message_start',0,0).n('rules','Резерв, срок и отсутствие дубля','rule',1,0).n('allowed','Оплата разрешена?','xor',2,0).n('intent','Commit payment и постоянного id','service',3,0)
m.n('charge','Получить результат оплаты','call',4,0,called='external-operation').n('money','Записать денежный успех','service',4,1).n('cancel','Отмена уже начата?','xor',3,1)
m.n('compensate','Завершить отмену и refund','call',2,1,called='cancellation').n('compend','Компенсация подтверждена','end',1,1)
m.n('book','Создать и проверить paymentin','call',3,2,called='external-operation').n('paid','Разрешить комплектацию','service',4,2).n('ok','PAID; учёт подтверждён','end',4,3)
m.n('decline','Сохранить доказанный отказ','service',2,3).n('bad','Оплата не выполнена','end',1,3)
m.n('incident','Зафиксировать долг учёта','service',3,4).n('admin','Создать согласованное исправление','user',2,4)
m.f('start','rules').f('rules','allowed').f('allowed','intent','Да').f('allowed','decline','Нет',True).f('intent','charge').f('charge','money').f('money','cancel').f('cancel','compensate','Да').f('compensate','compend').f('cancel','book','Нет',True).f('book','paid').f('paid','ok').f('decline','bad')
m.failure('charge','decline','charge_error').failure('book','incident','book_error').failure('compensate','incident','cancel_error').f('incident','admin').f('admin','book').incident('charge',0,5)
m.msg('start','buyer','in','Команда').msg('charge','payment','out','PUT / GET payments').msg('charge','payment','in','Серверный результат').msg('book','ms','out','POST / GET paymentin')

m=Model('shipment','BP-06. Комплектация и отгрузка',6,('admin','ms'),
 'Доступное количество исключает отменённое и закреплённое. Отгрузка только после денег и paymentin. Подтверждение demand не равно handover. Частичная отгрузка не закрывает оставшееся количество.')
m.n('start','Команда администратора','message_start',0,0).n('rules','Проверить оплату и количества','rule',1,0).n('allowed','Исполнение разрешено?','xor',2,0).n('claim','Commit shipment_items и outbox','service',3,0)
m.n('pick','Скомплектовать выбранное количество','user',4,0).n('template','Получить шаблон demand/new','call',4,1,called='external-operation').n('create','Создать и проверить demand','call',3,1,called='external-operation')
m.n('confirmed','Записать CONFIRMED и количества','service',2,1).n('handover','Подтвердить передачу товара','user',1,1).n('save','Записать HANDED_OVER','service',0,2)
m.n('all','Всё неотменённое передано?','xor',1,2).n('complete','Записать COMPLETED','service',2,2).n('partial','Сохранить частичное исполнение','service',1,3).n('ok','Исполнение сохранено','end',2,3)
m.n('reject','Снять доказанно отвергнутое закрепление','service',4,3).n('bad','Отгрузка не создана','end',4,4)
m.f('start','rules').f('rules','allowed').f('allowed','claim','Да').f('allowed','bad','Нет',True).f('claim','pick').f('pick','template').f('template','create').f('create','confirmed').f('confirmed','handover').f('handover','save').f('save','all').f('all','complete','Да').f('all','partial','Нет',True).f('complete','ok').f('partial','ok').f('reject','bad')
m.failure('template','reject','template_error').failure('create','reject','create_error').incident('create',0,5)
m.msg('start','admin','in','Позиции / количество').msg('create','ms','out','POST / GET demand').msg('create','ms','in','Проведённая отгрузка')

m=Model('cancellation','BP-07. Отмена неисполненного остатка',7,('buyer','payment','ms'),
 'Отмена по запросу либо истечению срока 15 мин. Неизвестные деньги/отгрузки выясняются до освобождения. Выполненное количество не отменяется. Refund — существующее денежное обязательство, не новая покупка.')
m.n('start','Запрос отмены','message_start',0,0).n('timer','Проверка срока раз в минуту','timer_start',0,1,cycle='R/PT1M')
m.n('select','Найти запрос / истёкший заказ','service',1,0).n('found','Есть основание?','xor',2,0).n('none','Изменений нет','end',3,0)
m.n('lock','Lock заказа; проверить остаток','rule',2,1).n('reconcile','Выяснить деньги и отгрузки','call',3,1,called='external-operation').n('qty','Есть неисполненное?','xor',4,1)
m.n('intent','Закрепить отменяемые позиции','service',4,2).n('release','Подтвердить снятие резерва','call',3,2,called='external-operation').n('money','Нужно вернуть деньги?','xor',2,2)
m.n('refund','Выполнить прежнее обязательство refund','call',1,2,called='external-operation').n('book','Создать и проверить paymentout','call',1,3,called='external-operation')
m.n('save','Сохранить итог отмены и историю','service',2,3).n('ok','Отмена остатка подтверждена','end',3,3)
m.n('incident','Сохранить gate / долг; инцидент','service',4,4).n('admin','Разрешить конфликт и продолжить','user',3,4)
m.f('start','select').f('timer','select').f('select','found').f('found','none','Нет',True).f('found','lock','Да').f('lock','reconcile').f('reconcile','qty').f('qty','none','Нет; возврат отдельно',True).f('qty','intent','Да').f('intent','release').f('release','money').f('money','refund','Оплаченная часть').f('refund','book').f('book','save').f('money','save','Нет',True).f('save','ok')
m.failure('reconcile','incident','reconcile_error').failure('release','incident','release_error').failure('refund','incident','refund_error').failure('book','incident','book_error').f('incident','admin').f('admin','reconcile')
m.msg('start','buyer','in','Отмена').msg('release','ms','out','PUT customerorder').msg('refund','payment','out','PUT / GET refunds').msg('book','ms','out','POST / GET paymentout')

m=Model('return','BP-08. Частичный возврат товара и денег',7,('buyer','payment','ms'),
 'Одна заявка относится к одной переданной отгрузке. Количества учитывают одобренные обязательства; refund ограничен исходной оплатой. Приём товара не откатывается из-за сбоя возврата денег.')
m.n('start','Заявка покупателя','message_start',0,0).n('rules','Проверить shipment и доступный возврат','rule',1,0).n('decision','Рассмотреть заявку','user',2,0).n('approved','Заявка одобрена?','xor',3,0)
m.n('reject','Записать отказ без движений','service',4,0).n('bad','Заявка отклонена','end',4,1)
m.n('claim','Закрепить одобренное количество','service',3,1).n('receipt','Принять фактическое количество','user',2,1).n('stock','Создать и проверить salesreturn','call',1,1,called='external-operation')
m.n('obligation','STOCK_CONFIRMED; сохранить refund','service',0,2).n('refund','Вернуть сумму принятой части','call',1,2,called='external-operation').n('book','Создать и проверить paymentout','call',2,2,called='external-operation')
m.n('save','Закрыть заявку; сохранить историю','service',3,2).n('ok','Товар и деньги подтверждены','end',4,2)
m.n('incident','Сохранить факт товара и денежный долг','service',2,4).n('admin','Уточнить исход / исправить причину','user',3,4)
m.f('start','rules').f('rules','decision').f('decision','approved').f('approved','reject','Нет',True).f('reject','bad').f('approved','claim','Да').f('claim','receipt').f('receipt','stock').f('stock','obligation').f('obligation','refund').f('refund','book').f('book','save').f('save','ok')
# A retry resumes the recorded failed step. It never repeats a confirmed stock receipt.
m.n('resume','Какой шаг не подтверждён?','xor',1,4)
m.failure('stock','incident','stock_error').failure('refund','incident','refund_error').failure('book','incident','book_error').f('incident','admin').f('admin','resume').f('resume','stock','Товар').f('resume','refund','Деньги').f('resume','book','Только учёт',True).incident('refund',0,5)
m.msg('start','buyer','in','shipmentId / позиции').msg('stock','ms','out','POST / GET salesreturn').msg('refund','payment','out','PUT / GET refunds').msg('book','ms','out','POST / GET paymentout')

# The same logical operation returns its stored terminal result on resume.
m=MODELS['external-operation']
m.n('done','Итог уже сохранён?','xor',1,0)
for n in m.nodes:
 if n['id'].endswith('_claim'):n.update(col=2,row=0)
 elif n['id'].endswith('_known'):n.update(col=3,row=0)
 elif n['id'].endswith('_send'):n.update(col=4,row=0)
 elif n['id'].endswith('_receive'):n.update(col=4,row=1)
 elif n['id'].endswith('_unknown'):n.update(col=4,row=2)
 elif n['id'].endswith('_lookup'):n.update(col=3,row=2)
m.edges=[f for f in m.edges if not (f['source']==m.key+'_start' and f['target']==m.key+'_claim')]
# Preserve unique IDs after removing an edge.
for i,f in enumerate(m.edges):f['id']=m.key+'_Flow_'+str(i+1)
m.f('start','done').f('done','ok','CONFIRMED').f('done','reject','REJECTED').f('done','claim','Незавершено',True)

# Recovery resumes the failed saved step; confirmed effects are not replayed.
m=MODELS['payment']
m.n('cancel_admin','Разрешить компенсацию','user',0,4)
for f in m.edges:
 if f['source']==m.key+'_cancel_error':f['target']=m.key+'_cancel_admin'
m.f('cancel_admin','compensate')
m=MODELS['return']
for n in m.nodes:
 if n['id']==m.key+'_incident':n['label']='Сохранить подтверждённое; инцидент'
m=MODELS['cancellation']
for n in m.nodes:
 if n['id']==m.key+'_start':n.update(kind='start',label='Принятая команда / компенсация')
for msg in m.messages:
 if msg['node']==m.key+'_start':msg['node']=m.key+'_select'
m.n('resume','Какой шаг продолжить?','xor',2,4)
for f in m.edges:
 if f['source']==m.key+'_admin':f['target']=m.key+'_resume'
m.f('resume','reconcile','Сверка').f('resume','release','Резерв').f('resume','refund','Деньги').f('resume','book','Только учёт',True)

for m in MODELS.values():m.rows=max(n['row'] for n in m.nodes)+1

# Drawing and BPMN serialization share the same identities, topology and positions.
ACTORS={'ms':'МойСклад','payment':'Платёжная заглушка','buyer':'Покупатель','admin':'Администратор','provider':'Внешний провайдер'}
COLORS={'task':'#ffffff','gateway':'#fff7dd','error':'#fff0ee','event':'#ffffff'}
def geometry(n):
 kind=n['kind'];x=100+n['col']*180;y=200+n['row']*120
 if kind.startswith('boundary'):
  a=next(x for m in MODELS.values() for x in m.nodes if x['id']==n['attached']);ax,ay,aw,ah=geometry(a);return (ax+8 if n['kind']=='boundary_timer' else ax+aw-23),ay+ah-18,36,36
 if kind in ('xor','parallel','event_gateway'):return x+40,y+5,50,50
 if kind in ('start','end','timer','message_start','timer_start','error_end'):return x+50,y+10,40,40
 return x,y,140,70

def actor_boxes(m):
 boxes={};i=0
 for actor in m.actors:
  if actor in ('buyer','admin'):boxes[actor]=(40,60,980,80)
  else:boxes[actor]=(1080,180+i*210,140,170);i+=1
 return boxes

def mx_model(m):
 g=E.Element('mxGraphModel',{'dx':'1280','dy':'1000','grid':'1','gridSize':'10','guides':'1','tooltips':'1','connect':'1','arrows':'1','fold':'1','page':'0','pageScale':'1','pageWidth':'1280','pageHeight':str(330+m.rows*120),'math':'0','shadow':'0','background':'#ffffff','adaptiveColors':'auto'})
 root=E.SubElement(g,'root');E.SubElement(root,'mxCell',{'id':'0'});E.SubElement(root,'mxCell',{'id':'1','parent':'0'})
 def vertex(id,value,style,x,y,w,h,parent='1',**attrs):
  c=E.SubElement(root,'mxCell',{'id':id,'value':value,'style':style,'vertex':'1','parent':parent,**attrs});E.SubElement(c,'mxGeometry',{'x':str(x),'y':str(y),'width':str(w),'height':str(h),'as':'geometry'});return c
 def edge(id,a,b,value,style):
  c=E.SubElement(root,'mxCell',{'id':id,'source':a,'target':b,'value':value,'style':style,'edge':'1','parent':'1'});E.SubElement(c,'mxGeometry',{'relative':'1','as':'geometry'})
 vertex(m.key+'_title',m.title,'text;html=1;align=left;verticalAlign=middle;fontSize=22;fontStyle=1;fontColor=#172c42;',40,10,1100,45)
 pool=m.key+'_Pool_shop';vertex(pool,'Магазин · API, фоновые операции и сотрудники','swimlane;html=1;horizontal=0;startSize=35;collapsible=0;fillColor=#ffffff;swimlaneFillColor=#ffffff;strokeColor=#405367;fontSize=16;fontStyle=1;',40,160,980,m.rows*120+65)
 for actor,box in actor_boxes(m).items():
  vertex(m.key+'_Pool_'+actor,ACTORS[actor],'swimlane;html=1;horizontal=0;startSize=35;collapsible=0;fillColor=#f2f4f7;swimlaneFillColor=#ffffff;strokeColor=#6b7785;fontSize=14;',*box)
 for n in m.nodes:
  k=n['kind'];style='html=1;whiteSpace=wrap;fontFamily=Arial;fontSize=14;fontColor=#172c42;strokeColor=#405367;strokeWidth=1.5;fillColor=#ffffff;'
  if k in ('service','user','rule','send','receive','call'):
   marker={'service':'service','user':'user','rule':'businessRule','send':'send','receive':'receive','call':'abstract'}[k]
   style+='shape=mxgraph.bpmn.task2;rectStyle=rounded;size=10;taskMarker='+marker+';spacingLeft=6;spacingRight=6;'
   if k=='call':style+='bpmnShapeType=call;isLoopSub=1;strokeWidth=1.5;'
   if n.get('multi'):style+='isLoopMultiSeq=1;'
  elif k in ('xor','parallel','event_gateway'):
   typ={'xor':'exclusive','parallel':'parallel','event_gateway':'event'}[k]
   style+='shape=mxgraph.bpmn.gateway2;perimeter=rhombusPerimeter;outline=none;symbol=none;gwType='+typ+';fillColor=#fff7dd;verticalLabelPosition=bottom;verticalAlign=top;labelBackgroundColor=#ffffff;labelWidth=145;labelPerimeter=1;'
  else:
   outline='standard' if k in ('start','message_start','timer_start') else 'end' if k in ('end','error_end') else 'catching'
   symbol='timer' if 'timer' in k else 'message' if k=='message_start' else 'error' if 'error' in k else 'general'
   if k.startswith('boundary'):outline='boundInt' if n.get('interrupting',True) else 'boundNonint'
   style+='shape=mxgraph.bpmn.event;perimeter=ellipsePerimeter;aspect=fixed;outline='+outline+';symbol='+symbol+';verticalLabelPosition=bottom;verticalAlign=top;labelBackgroundColor=#ffffff;labelWidth=145;labelPerimeter=1;'
   if k in ('boundary_error','error_end'):style+='fillColor=#fff0ee;strokeColor=#a13e37;'
  x,y,w,h=geometry(n)
  # Child vertices make pool membership explicit; positions remain identical to BPMN DI.
  vertex(n['id'],n['label'],style,x-40,y-160,w,h,pool)
 for f in m.edges:
  style='edgeStyle=orthogonalEdgeStyle;rounded=0;html=1;endArrow=blockThin;endFill=1;strokeWidth=1.3;strokeColor=#405367;fontSize=12;labelBackgroundColor=#ffffff;'
  if f['default']:style+='startArrow=dash;startFill=0;'
  if f['label']:style+='labelPlacement=auto;'
  edge(f['id'],f['source'],f['target'],f['label'],style)
  c=root[-1];c.set('parent',pool)
  if f['label']:
   a=next(n for n in m.nodes if n['id']==f['source']);b=next(n for n in m.nodes if n['id']==f['target'])
   E.SubElement(c.find('mxGeometry'),'mxPoint',{'x':'85' if a['col']==b['col'] else '0','y':'0' if a['col']==b['col'] else '-12','as':'offset'})
 for msg in m.messages:
  a=msg['node'];b=m.key+'_Pool_'+msg['actor']
  if msg['direction']=='in':a,b=b,a
  edge(msg['id'],a,b,'' if msg['actor'] in ('buyer','admin') else msg['label'],'edgeStyle=orthogonalEdgeStyle;html=1;dashed=1;dashPattern=6 4;startArrow=oval;startFill=0;endArrow=open;endFill=0;strokeColor=#738093;strokeWidth=1.2;fontSize=12;labelBackgroundColor=#ffffff;labelPlacement=auto;')
  c=root[-1]
  if msg['actor'] not in ('buyer','admin'):
   c.set('style',c.get('style')+'exitX=1;exitY=1;entryX=1;entryY=1;jettySize=30;')
  else:
   node=next(n for n in m.nodes if n['id']==msg['node']);x,y,w,h=geometry(node);port=max(.02,min(.97,(x-60)/980))
   vertex(msg['id']+'_label',msg['label'],'text;html=1;whiteSpace=wrap;align=center;fontSize=12;fontColor=#405367;fillColor=#ffffff;',x-55,143,145,24)
   if msg['direction']=='out':c.set('style',c.get('style')+f'exitX=0;exitY=0;entryX={port};entryY=1;jettySize=20;')
   else:c.set('style',c.get('style')+f'exitX={port};exitY=1;entryX=0;entryY=0;jettySize=20;')
 vertex(m.key+'_legend','BPMN 2.0 · сплошная стрелка — sequence flow внутри пула; пунктир — message flow между участниками.\nТолстая рамка и + — вызов подпроцесса; событие на границе — обработчик ошибки / таймера.','text;html=1;whiteSpace=wrap;align=left;fontSize=13;fontColor=#405367;',40,250+m.rows*120,1160,55)
 vertex(m.key+'_note_bracket','','shape=mxgraph.flowchart.annotation_2;html=1;strokeColor=#8a96a5;fillColor=none;',40,315+m.rows*120,22,75)
 vertex(m.key+'_note',m.note,'text;html=1;whiteSpace=wrap;align=left;verticalAlign=top;fontSize=13;fontColor=#405367;',72,315+m.rows*120,1125,75)
 return g

def elem_type(n):
 return {'start':'startEvent','message_start':'startEvent','timer_start':'startEvent','end':'endEvent','error_end':'endEvent','timer':'intermediateCatchEvent','boundary_timer':'boundaryEvent','boundary_error':'boundaryEvent','xor':'exclusiveGateway','parallel':'parallelGateway','event_gateway':'eventBasedGateway','call':'callActivity','rule':'businessRuleTask','service':'serviceTask','send':'sendTask','receive':'receiveTask','user':'userTask'}[n['kind']]

def bpmn(models):
 defs=E.Element(tag('definitions'),{'id':'Definitions_Task9','targetNamespace':'https://example.com/task9/bpmn','exporter':'Task9 shared-model generator','exporterVersion':'1'})
 E.SubElement(defs,tag('error'),{'id':'Error_BusinessRejected','name':'Доказанный отказ без незавершённого эффекта','errorCode':'BUSINESS_REJECTED'})
 for m in models:
  for n in m.nodes:
   if n['kind']=='message_start':E.SubElement(defs,tag('message'),{'id':n['id']+'_Message','name':n['label']})
  for actor in m.actors:
   pass
 for m in models:
  proc=E.SubElement(defs,tag('process'),{'id':'Process_'+m.key,'name':m.title,'isExecutable':'false'})
  E.SubElement(proc,tag('documentation')).text=m.note+' Это аналитическая модель; выражения и HTTP-задачи не являются готовым исполняемым процессом.'
  for n in m.nodes:
   attrs={'id':n['id'],'name':n['label']};k=n['kind']
   if k=='call':attrs['calledElement']='Process_'+n['called']
   if k.startswith('boundary'):attrs.update(attachedToRef=n['attached'],cancelActivity=str(n.get('interrupting',True)).lower())
   defaults=[f for f in m.edges if f['source']==n['id'] and f['default']]
   if defaults:attrs['default']=defaults[0]['id']
   item=E.SubElement(proc,tag(elem_type(n)),attrs)
   E.SubElement(item,tag('documentation')).text=n.get('doc',n['label'])
   for f in m.edges:
    if f['target']==n['id']:E.SubElement(item,tag('incoming')).text=f['id']
   for f in m.edges:
    if f['source']==n['id']:E.SubElement(item,tag('outgoing')).text=f['id']
   if k=='message_start':E.SubElement(item,tag('messageEventDefinition'),{'id':n['id']+'_Def','messageRef':n['id']+'_Message'})
   if k in ('timer','timer_start','boundary_timer'):
    ev=E.SubElement(item,tag('timerEventDefinition'),{'id':n['id']+'_Def'})
    E.SubElement(ev,tag('timeCycle' if 'cycle' in n else 'timeDuration'),{'{'+XSI+'}type':'bpmn:tFormalExpression'}).text=n.get('cycle',n.get('duration','PT1M'))
   if k in ('boundary_error','error_end'):E.SubElement(item,tag('errorEventDefinition'),{'id':n['id']+'_Def','errorRef':'Error_BusinessRejected'})
   if n.get('multi'):
    loop=E.SubElement(item,tag('multiInstanceLoopCharacteristics'),{'isSequential':'true'})
    E.SubElement(loop,tag('loopCardinality'),{'{'+XSI+'}type':'bpmn:tFormalExpression'}).text=n['cardinality']
  for f in m.edges:
   el=E.SubElement(proc,tag('sequenceFlow'),{'id':f['id'],'sourceRef':f['source'],'targetRef':f['target'],'name':f['label']})
   source=next(n for n in m.nodes if n['id']==f['source'])
   if source['kind']=='xor' and f['label'] and not f['default']:
    E.SubElement(el,tag('conditionExpression'),{'{'+XSI+'}type':'bpmn:tFormalExpression'}).text=f['label']
  collab=E.SubElement(defs,tag('collaboration'),{'id':'Collaboration_'+m.key})
  E.SubElement(collab,tag('participant'),{'id':m.key+'_Pool_shop','name':'Магазин','processRef':'Process_'+m.key})
  for actor in m.actors:E.SubElement(collab,tag('participant'),{'id':m.key+'_Pool_'+actor,'name':ACTORS[actor]})
  for msg in m.messages:
   a,b=msg['node'],m.key+'_Pool_'+msg['actor']
   if msg['direction']=='in':a,b=b,a
   E.SubElement(collab,tag('messageFlow'),{'id':msg['id'],'name':msg['label'],'sourceRef':a,'targetRef':b})
  diagram=E.SubElement(defs,'{'+DI+'}BPMNDiagram',{'id':m.key+'_Diagram','name':m.title})
  plane=E.SubElement(diagram,'{'+DI+'}BPMNPlane',{'id':m.key+'_Plane','bpmnElement':'Collaboration_'+m.key})
  def shape(id,x,y,w,h,**attrs):
   sh=E.SubElement(plane,'{'+DI+'}BPMNShape',{'id':id+'_DI','bpmnElement':id,**attrs});E.SubElement(sh,'{'+DC+'}Bounds',{'x':str(x),'y':str(y),'width':str(w),'height':str(h)})
  shape(m.key+'_Pool_shop',40,160,980,m.rows*120+65,isHorizontal='true')
  for actor,box in actor_boxes(m).items():shape(m.key+'_Pool_'+actor,*box,isHorizontal='true')
  for n in m.nodes:shape(n['id'],*geometry(n),**({'isExpanded':'false'} if n['kind']=='call' else {}))
  def points(a,b):
   ax,ay,aw,ah=a;bx,by,bw,bh=b
   # Orthogonal DI routes, endpoints lie on activity boundaries.
   if abs(ay-by)<35:
    if ax<bx:return [(ax+aw,ay+ah/2),(bx,by+bh/2)]
    return [(ax,ay+ah/2),(bx+bw,by+bh/2)]
   if abs(ax-bx)<60:return [(ax+aw/2,ay+ah),(bx+bw/2,by)] if ay<by else [(ax+aw/2,ay),(bx+bw/2,by+bh)]
   return [(ax+aw/2,ay+ah),(ax+aw/2,(ay+ah+by)/2),(bx+bw/2,(ay+ah+by)/2),(bx+bw/2,by)]
  bounds={n['id']:geometry(n) for n in m.nodes};bounds.update({m.key+'_Pool_'+a:b for a,b in actor_boxes(m).items()})
  for f in m.edges:
   e=E.SubElement(plane,'{'+DI+'}BPMNEdge',{'id':f['id']+'_DI','bpmnElement':f['id']})
   for x,y in points(bounds[f['source']],bounds[f['target']]):E.SubElement(e,'{'+DD+'}waypoint',{'x':str(x),'y':str(y)})
  for msg in m.messages:
   a,b=msg['node'],m.key+'_Pool_'+msg['actor']
   if msg['direction']=='in':a,b=b,a
   e=E.SubElement(plane,'{'+DI+'}BPMNEdge',{'id':msg['id']+'_DI','bpmnElement':msg['id']})
   for x,y in points(bounds[a],bounds[b]):E.SubElement(e,'{'+DD+'}waypoint',{'x':str(x),'y':str(y)})
 # BPMN root elements precede all diagram-interchange elements.
 diagrams=[child for child in list(defs) if child.tag=='{'+DI+'}BPMNDiagram']
 for child in diagrams:defs.remove(child)
 for child in diagrams:defs.append(child)
 return defs

def dependencies(key,seen=None):
 seen=set() if seen is None else seen
 if key in seen:return seen
 seen.add(key)
 for n in MODELS[key].nodes:
  if n['kind']=='call':dependencies(n['called'],seen)
 return seen

def write(path,root):
 E.indent(root,space='  ');E.ElementTree(root).write(path,encoding='utf-8',xml_declaration=True)

def main():
 OUT.mkdir(parents=True,exist_ok=True)
 combined=E.Element('mxfile',{'host':'app.diagrams.net','type':'device','version':'29.0.0','agent':'Task9 BPMN 2.0','modified':'2026-12-07T21:00:00Z'})
 xmls={}
 order=['catalog-sync','stock-sync','checkout','reservation','payment','shipment','cancellation','return','quote-validation','external-operation']
 for key in order:
  m=MODELS[key];mx=mx_model(m);xmls[key]=E.tostring(mx,encoding='unicode')
  doc=E.Element('mxfile',{'host':'app.diagrams.net','type':'device','version':'29.0.0','agent':'Task9 BPMN 2.0'})
  page=E.SubElement(doc,'diagram',{'id':key,'name':m.title});page.append(mx)
  write(OUT/(key+'.drawio'),doc)
  page=E.SubElement(combined,'diagram',{'id':key,'name':m.title});page.append(mx_model(m))
  used=dependencies(key);write(OUT/(key+'.bpmn'),bpmn([MODELS[k] for k in order if k in used]))
 write(OUT/'bpmn-all.drawio',combined)
 write(OUT/'bpmn-all.bpmn',bpmn([MODELS[k] for k in order]))
 spec={k:dict(title=m.title,rows=m.rows,actors=m.actors,note=m.note,nodes=m.nodes,edges=m.edges,messages=m.messages) for k,m in MODELS.items()}
 (OUT/'process-models.json').write_text(json.dumps(spec,ensure_ascii=False,indent=2)+'\n')
 Path('/tmp/task9-drawio-xmls.json').write_text(json.dumps(xmls,ensure_ascii=False))
 print(json.dumps({k:{'nodes':len(MODELS[k].nodes),'flows':len(MODELS[k].edges)} for k in order},ensure_ascii=False))
if __name__=='__main__':main()
