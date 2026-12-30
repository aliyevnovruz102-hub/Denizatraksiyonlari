import React, { useEffect, useMemo, useState } from "react";
import { Navigate } from "react-router";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useAuth } from "../helpers/useAuth";
import { Button } from "../components/Button";
import { Input } from "../components/Input";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "../components/Select";
import styles from "./_index.module.css";
import { getCounter } from "../endpoints/counter_GET.schema";
import { postSale } from "../endpoints/sale_POST.schema";
import { postAdmin } from "../endpoints/admin_POST.schema";
import { getReport } from "../endpoints/report_GET.schema";
import { postExpense } from "../endpoints/expense_POST.schema";
import { postWorkday } from "../endpoints/workday_POST.schema";
import { addPendingExpense, addPendingSale, getCachedCounter, getPendingExpenses, getPendingSales, removePendingExpense, removePendingSale, saveCachedCounter } from "../helpers/offlineStore";

export default function HomePage() {
  const { authState, logout } = useAuth();
  const queryClient = useQueryClient();
  const counter = useQuery({ queryKey: ["counter"], queryFn: async () => {
    try { const data = await getCounter(); saveCachedCounter(data); return data; }
    catch (error) { const cached = getCachedCounter(); if (cached) return cached; throw error; }
  }, enabled: authState.type === "authenticated" });
  const [pendingSales, setPendingSales] = useState(getPendingSales);
  const [pendingExpenses, setPendingExpenses] = useState(getPendingExpenses);
  const [online, setOnline] = useState(typeof navigator === "undefined" ? true : navigator.onLine);
  const [quantity, setQuantity] = useState("1");
  const [serviceId, setServiceId] = useState("");
  const [paymentMethod, setPaymentMethod] = useState<"cash" | "card">("cash");
  const [section, setSection] = useState<"sale" | "history" | "admin" | "catalog" | "reports" | "expenses" | "closedDays">("sale");
  const [reportPeriod, setReportPeriod] = useState<"day" | "month">("day");
  const [employeeFirstName, setEmployeeFirstName] = useState("");
  const [employeeLastName, setEmployeeLastName] = useState("");
  const [employeeLogin, setEmployeeLogin] = useState("");
  const [employeePassword, setEmployeePassword] = useState("");
  const [registrationOpen, setRegistrationOpen] = useState(false);
  const [priceDraft, setPriceDraft] = useState<Record<string, string>>({});
  const [adminMessage, setAdminMessage] = useState("");
  const [newServiceName, setNewServiceName] = useState("");
  const [newServiceUnit, setNewServiceUnit] = useState("gediş");
  const [newServicePrice, setNewServicePrice] = useState("");
  const [newServiceCategory, setNewServiceCategory] = useState("Su idmanı");
  const [expenseTitle, setExpenseTitle] = useState("");
  const [expenseAmount, setExpenseAmount] = useState("");

  const services = counter.data?.services ?? [];
  const selected = services.find(service => service.id === serviceId);
  const count = Math.max(1, Number(quantity) || 1);
  const total = useMemo(() => (selected?.price ?? 0) * count, [selected?.price, count]);

  const saleMutation = useMutation({
    mutationFn: async (input: Parameters<typeof postSale>[0]) => {
      if (typeof navigator !== "undefined" && !navigator.onLine) {
        if (!selected) throw new Error("Attraksion məlumatı tapılmadı");
        const item = addPendingSale({ serviceId: input.serviceId, serviceName: selected.name, quantity: input.quantity, total: selected.price * input.quantity, employeeName: authState.type === "authenticated" ? authState.user.displayName : "İşçi", paymentMethod: input.paymentMethod });
        return { ok: true as const, queued: true as const, localId: item.localId };
      }
      await postSale(input);
      return { ok: true as const, queued: false as const };
    },
    onSuccess: async result => {
      setPendingSales(getPendingSales());
      await queryClient.invalidateQueries({ queryKey: ["counter"] });
      setQuantity("1");
      if (result.queued) setAdminMessage("İnternet yoxdur. Satış planşetdə saxlanıldı; internet gələndə göndəriləcək.");
      if (authState.type === "authenticated" && authState.user.role === "admin") setSection("history");
    },
  });
  const adminMutation = useMutation({
    mutationFn: postAdmin,
    onSuccess: async result => {
      await Promise.all([queryClient.invalidateQueries({ queryKey: ["counter"] }), queryClient.invalidateQueries({ queryKey: ["report"] })]);
      setAdminMessage(result.message);
      setEmployeeFirstName("");
      setEmployeeLastName("");
      setEmployeeLogin("");
      setEmployeePassword("");
      setRegistrationOpen(false);
    },
  });
  const deleteSaleMutation = useMutation({
    mutationFn: postAdmin,
    onSuccess: async result => {
      await Promise.all([queryClient.invalidateQueries({ queryKey: ["counter"] }), queryClient.invalidateQueries({ queryKey: ["report"] })]);
      setAdminMessage(result.message);
    },
  });
  const expenseMutation = useMutation({
    mutationFn: async (input: Parameters<typeof postExpense>[0]) => {
      if (typeof navigator !== "undefined" && !navigator.onLine) {
        const item = addPendingExpense(input);
        return { ok: true as const, queued: true as const, localId: item.localId };
      }
      await postExpense(input);
      return { ok: true as const, queued: false as const };
    },
    onSuccess: async result => {
      setPendingExpenses(getPendingExpenses());
      if (!result.queued) await queryClient.invalidateQueries({ queryKey: ["report"] });
      setExpenseTitle("");
      setExpenseAmount("");
      setAdminMessage(result.queued ? "İnternet yoxdur. Xərc cihazda saxlanıldı; internet gələndə göndəriləcək." : "Xərc yadda saxlanıldı");
    },
  });
  const workdayMutation = useMutation({
    mutationFn: postWorkday,
    onSuccess: async result => {
      await Promise.all([queryClient.invalidateQueries({ queryKey: ["counter"] }), queryClient.invalidateQueries({ queryKey: ["report"] })]);
      setAdminMessage(result.message);
    },
  });
  const report = useQuery({
    queryKey: ["report", reportPeriod],
    queryFn: () => getReport(reportPeriod),
    enabled: authState.type === "authenticated" && authState.user.role === "admin" && (section === "reports" || section === "expenses"),
  });

  useEffect(() => {
    const update = () => setOnline(navigator.onLine);
    window.addEventListener("online", update);
    window.addEventListener("offline", update);
    return () => { window.removeEventListener("online", update); window.removeEventListener("offline", update); };
  }, []);

  useEffect(() => {
    if (!online || pendingSales.length === 0) return;
    let cancelled = false;
    const sync = async () => {
      for (const sale of getPendingSales()) {
        if (cancelled || !navigator.onLine) break;
        try {
          await postSale({ serviceId: sale.serviceId, quantity: sale.quantity, paymentMethod: sale.paymentMethod, clientSaleId: sale.localId });
          removePendingSale(sale.localId);
          if (!cancelled) setPendingSales(getPendingSales());
        } catch {
          // Keep unsent sales locally; retry on the next explicit reconnect/reload.
          break;
        }
      }
      if (!cancelled) await queryClient.invalidateQueries({ queryKey: ["counter"] });
    };
    void sync();
    return () => { cancelled = true; };
  }, [online, pendingSales.length, queryClient]);

  useEffect(() => {
    if (!online || pendingExpenses.length === 0) return;
    let cancelled = false;
    const syncExpenses = async () => {
      for (const expense of getPendingExpenses()) {
        if (cancelled || !navigator.onLine) break;
        try {
          await postExpense({ title: expense.title, amount: expense.amount });
          removePendingExpense(expense.localId);
          if (!cancelled) setPendingExpenses(getPendingExpenses());
        } catch {
          break;
        }
      }
      if (!cancelled) await queryClient.invalidateQueries({ queryKey: ["report"] });
    };
    void syncExpenses();
    return () => { cancelled = true; };
  }, [online, pendingExpenses.length, queryClient]);

  if (authState.type === "loading") return <main className={styles.loading}>Yüklənir…</main>;
  if (authState.type !== "authenticated") return <Navigate to="/login" replace />;

  const isAdmin = authState.user.role === "admin";
  const addSale = () => { if (selected) saleMutation.mutate({ serviceId: selected.id, quantity: count, paymentMethod }); };

  return <main className={styles.page}>
    <section className={styles.workday} aria-live="polite"><strong>{online ? "İnternet bağlantısı var" : "Offline rejim · İnternet yoxdur"}</strong><small>{pendingSales.length || pendingExpenses.length ? `${pendingSales.length} satış və ${pendingExpenses.length} xərc göndərilməyi gözləyir` : "Gözləyən satış və xərc yoxdur"}</small></section>
    <header className={styles.header}>
      <div><h1>Deniz Attraksionları</h1><p>{authState.user.displayName} · {isAdmin ? "Admin" : "İşçi"}</p></div>
      <Button variant="outline" size="sm" onClick={() => void logout()}>Çıxış</Button>
    </header>

    <section className={styles.workday}>
      <div><strong>{counter.data?.openDay ? "İş günü açıqdır" : "İş günü bağlıdır"}</strong><small>{counter.data?.openDay ? "Açan: " + counter.data.openDay.startedByName + " · " + new Date(counter.data.openDay.startedAt).toLocaleString("az-AZ") : "Satış yazmaq üçün əvvəlcə günü açın"}</small></div>
      {counter.data?.canManageWorkday && (counter.data.openDay
        ? <div className={styles.workdayActions}>
            <Button disabled={workdayMutation.isPending} onClick={() => { if (window.confirm("Günü bağlamaq istəyirsiniz? Satış olmasa da günü bağlaya bilərsiniz.")) workdayMutation.mutate({ action: "close" }); }}>{workdayMutation.isPending ? "Bağlanır…" : "Günü bağla"}</Button>
          </div>
        : <Button disabled={workdayMutation.isPending} onClick={() => workdayMutation.mutate({ action: "open" })}>{workdayMutation.isPending ? "Açılır…" : "Günü aç"}</Button>)}
      {workdayMutation.isError && <p className={styles.error}>{workdayMutation.error.message}</p>}
      {workdayMutation.isSuccess && <p className={styles.success}>{adminMessage}</p>}
    </section>

    <nav className={styles.tabs}>
      <Button variant={section === "sale" ? "primary" : "outline"} onClick={() => setSection("sale")}>Yeni satış</Button>
      <Button variant={section === "history" ? "primary" : "outline"} onClick={() => setSection("history")}>Satış tarixçəsi</Button>
      {isAdmin && <>
        <Button variant={section === "reports" ? "primary" : "outline"} onClick={() => setSection("reports")}>Günlük / Aylıq hesabat</Button>
        <Button variant={section === "closedDays" ? "primary" : "outline"} onClick={() => setSection("closedDays")}>Bağlanmış günlər</Button>
        <Button variant={section === "expenses" ? "primary" : "outline"} onClick={() => setSection("expenses")}>Xərclər</Button>
        <Button variant={section === "catalog" ? "primary" : "outline"} onClick={() => setSection("catalog")}>Attraksion əlavə et</Button>
        <Button variant={section === "admin" ? "primary" : "outline"} onClick={() => setSection("admin")}>Admin idarəetməsi</Button>
      </>}
    </nav>

    {section === "sale" ? <>
      <section className={styles.attractionSection} aria-label="Attraksionlar">
        <h2 className={styles.attractionHeading}>Attraksion seçin</h2>
        <div className={styles.attractionGrid}>
        {services.map((service, index) => <button type="button" className={`${styles.attractionCard} ${selected?.id === service.id ? styles.attractionCardActive : ""}`} key={service.id} onClick={() => { setServiceId(service.id); setQuantity("1"); }}>
          <span className={styles.attractionIcon} aria-hidden="true">{/Hidrosikl/i.test(service.name) ? <img src="/_cdn/static/1e2a7a79-b546-4d8e-8f4c-d5ecd506adfa.png" alt="Hidrosikl" className={styles.attractionIconImage} /> : /Kater/i.test(service.name) ? "🚤" : /Döş/i.test(service.name) ? "🛟" : /Banan/i.test(service.name) ? <img src="/_cdn/static/4a2f9523-13cf-4989-af20-5c2ee7ede7f4.png" alt="Dəniz bananı" className={styles.attractionIconImage} /> : ["🌊", "⛵", "🏄", "🛟", "🚤"][index % 5]}</span>
          <strong>{service.name}</strong><small>{service.price.toFixed(2)} AZN · {service.unit}</small><span className={styles.cardAction}>Satış pəncərəsini aç <span aria-hidden="true">↗</span></span>
        </button>)}
        </div>
      </section>
      {selected && <section className={styles.card}>
      <h2>{selected.name} — satış və ödəniş</h2>
      {!counter.data?.openDay && <p className={styles.error}>İş günü bağlıdır. Satış yazmaq üçün Admin və ya icazəli işçi günü açmalıdır.</p>}
      <label>Attraksion / xidmət</label>
      {counter.isLoading ? <p>Yüklənir…</p> : counter.isError ? <p>Xidmətləri yükləmək mümkün olmadı. Səhifəni yeniləyin.</p> : <Select value={selected?.id ?? ""} onValueChange={setServiceId}>
        <SelectTrigger><SelectValue placeholder="Xidmət seçin" /></SelectTrigger>
        <SelectContent>{services.map(service => <SelectItem key={service.id} value={service.id}>{service.category} · {service.name} — {service.price} AZN</SelectItem>)}</SelectContent>
      </Select>}
      <label>{selected.unit === "nəfər" || /kater|banan|döş/i.test(selected.name) ? "Adam sayı" : "Say"}</label>
      <Input type="number" min="1" step="1" value={quantity} onChange={event => setQuantity(event.target.value)} />
      <label>Ödəniş üsulu</label>
      <Select value={paymentMethod} onValueChange={value => setPaymentMethod(value as "cash" | "card")}>
        <SelectTrigger><SelectValue placeholder="Ödəniş üsulunu seçin" /></SelectTrigger>
        <SelectContent><SelectItem value="cash">Nağd</SelectItem><SelectItem value="card">Kart</SelectItem></SelectContent>
      </Select>
      <div className={styles.total}><span>Ümumi məbləğ</span><strong>{total.toFixed(2)} AZN</strong></div>
      <Button className={styles.submit} onClick={addSale} disabled={!selected || saleMutation.isPending || counter.isLoading || !counter.data?.openDay}>{saleMutation.isPending ? "Yazılır…" : "Ödənişi qeyd et"}</Button>
      {adminMessage && <p className={styles.success}>{adminMessage}</p>}
      {saleMutation.isError && <p className={styles.error}>{saleMutation.error.message}</p>}
      </section>}
    </> : section === "closedDays" && isAdmin ? <section className={styles.card}>
      <h2>Bağlanmış iş günləri</h2>
      <p className={styles.note}>Silinən günlər və onlara aid satış/xərclər birdəfəlik silinir. Arxiv bölməsi yoxdur.</p>
      {adminMessage && <p className={styles.success}>{adminMessage}</p>}{adminMutation.isError && <p className={styles.error}>{adminMutation.error.message}</p>}
      {(counter.data?.recentWorkdays ?? []).length === 0 ? <p className={styles.empty}>Hələ bağlanmış iş günü yoxdur.</p> : (counter.data?.recentWorkdays ?? []).map(day => {
        const summary = day.summary;
        return <article className={styles.dayArchive} key={day.id}>
          <strong>{new Date(day.startedAt).toLocaleDateString("az-AZ")} · Bağlandı</strong>
          <small>Açan: {day.startedByName ?? "—"} · Bağlayan: {day.closedByName ?? "—"} · {day.closedAt ? new Date(day.closedAt).toLocaleString("az-AZ") : "—"}</small>
          {summary && <div className={styles.reportGrid}><div><small>Ümumi satış</small><strong>{Number(summary.gross ?? 0).toFixed(2)} AZN</strong></div><div><small>Xərclər</small><strong>{Number(summary.expenseTotal ?? 0).toFixed(2)} AZN</strong></div><div><small>Xalis qazanc</small><strong>{Number(summary.net ?? 0).toFixed(2)} AZN</strong></div></div>}
          <Button size="sm" variant="outline" disabled={adminMutation.isPending} onClick={() => { const code = window.prompt("Bu günü birdəfəlik silmək üçün Adminin gizli kodunu daxil edin"); if (code && window.confirm("Bu iş gününü, ona aid bütün satışları və xərcləri birdəfəlik silmək istəyirsiniz? Bu əməliyyat geri qaytarılmır.")) adminMutation.mutate({ action: "deleteClosedDay", workDayId: String(day.id), adminCode: code }); }}>Günü birdəfəlik sil</Button>
        </article>;
      })}
    </section> : section === "history" ? <section className={styles.card}>
      <h2>Satış tarixçəsi</h2>
      {deleteSaleMutation.isError && <p className={styles.error}>{deleteSaleMutation.error.message}</p>}
      {counter.isLoading ? <p>Yüklənir…</p> : counter.isError ? <p className={styles.error}>Satışları yükləmək mümkün olmadı.</p> : <div className={styles.list}>{pendingSales.map(sale => <article className={styles.sale} key={sale.localId}><div><strong>{sale.serviceName} · Göndərilməyib</strong><small>{new Date(sale.createdAt).toLocaleString("az-AZ")} · {sale.employeeName} · {sale.quantity} vahid · {sale.paymentMethod === "card" ? "Kart" : "Nağd"}</small></div><b>{sale.total.toFixed(2)} AZN</b></article>)}{(counter.data?.sales ?? []).map(sale => <article className={styles.sale} key={sale.id}><div><strong>{sale.serviceName}</strong><small>{new Date(sale.createdAt).toLocaleString("az-AZ")} · {sale.employeeName} · {sale.quantity} vahid · {sale.paymentMethod === "card" ? "Kart" : "Nağd"}</small></div><div className={styles.saleActions}><b>{sale.total.toFixed(2)} AZN</b>{isAdmin && <Button size="sm" variant="outline" disabled={deleteSaleMutation.isPending} onClick={() => { if (window.confirm(sale.total.toFixed(2) + " AZN məbləğində bu ödənişi silmək istəyirsiniz?")) deleteSaleMutation.mutate({ action: "deleteSale", saleId: Number(sale.id) }); }}>Sil</Button>}</div></article>)}</div>}
    </section> : section === "reports" && isAdmin ? <section className={styles.card}>
      <h2>Satış hesabatları</h2>
      <Button size="sm" variant="outline" disabled={adminMutation.isPending} onClick={() => { const code = window.prompt("Bütün bağlanmış günləri birdəfəlik silmək üçün Adminin gizli kodunu daxil edin"); if (code && window.confirm("Bütün bağlanmış günlər, satışlar və xərclər birdəfəlik silinsin? Bu əməliyyat geri qaytarılmır.")) adminMutation.mutate({ action: "archiveAllReports", adminCode: code }); }}>Bütün bağlanmış günləri sil</Button>
      <div className={styles.tabs}>
        <Button variant={reportPeriod === "day" ? "primary" : "outline"} onClick={() => setReportPeriod("day")}>Bu gün</Button>
        <Button variant={reportPeriod === "month" ? "primary" : "outline"} onClick={() => setReportPeriod("month")}>Bu ay</Button>
      </div>
      {report.isLoading ? <p>Hesabat hazırlanır…</p> : report.isError ? <p className={styles.error}>{report.error.message}</p> : report.data && <>
        <div className={styles.total}><span>Ümumi satış məbləği</span><strong>{report.data.total.toFixed(2)} AZN</strong></div>
        <div className={styles.reportGrid}><div><small>Ümumi xərclər</small><strong>{report.data.expenseTotal.toFixed(2)} AZN</strong></div><div><small>Xalis qazanc</small><strong>{report.data.net.toFixed(2)} AZN</strong></div></div>
        <div className={styles.reportGrid}><div><small>Satış sayı</small><strong>{report.data.transactions}</strong></div><div><small>Satılan vahid</small><strong>{report.data.quantity}</strong></div><div><small>Orta çek</small><strong>{report.data.average.toFixed(2)} AZN</strong></div></div>
        <h2 className={styles.subheading}>İşçilər üzrə satış</h2>
        {report.data.employees.map(item => <div className={styles.sale} key={item.employeeName}><div><strong>{item.employeeName}</strong><small>{item.transactions} satış</small></div><b>{item.total.toFixed(2)} AZN</b></div>)}
        <h2 className={styles.subheading}>Attraksionlar üzrə satış</h2>
        {report.data.services.map(item => <div className={styles.sale} key={item.category + item.serviceName}><div><strong>{item.category} · {item.serviceName}</strong><small>{item.quantity} vahid</small></div><b>{item.total.toFixed(2)} AZN</b></div>)}
        <h2 className={styles.subheading}>Ödəniş üsulları</h2>
        {report.data.payments.map(item => <div className={styles.sale} key={item.paymentMethod}><div><strong>{item.paymentMethod === "card" ? "Kart" : "Nağd"}</strong><small>{item.transactions} əməliyyat</small></div><b>{item.total.toFixed(2)} AZN</b></div>)}
      </>}
    </section> : section === "expenses" && isAdmin ? <section className={styles.card}>
      <h2>Biznes xərcləri</h2>
      <p className={styles.note}>Xərclər yalnız açıq iş günündə qeydə alınır və yekun hesabatda nəzərə alınır.</p>
      <div className={styles.tabs}>
        <Button variant="outline" disabled={adminMutation.isPending} onClick={() => { const code = window.prompt("Admin təsdiq kodu"); if (code && window.confirm("Bugünkü xərclər birdəfəlik silinsin? Arxivdə saxlanılmayacaq.")) adminMutation.mutate({ action: "archiveExpenses", period: "day", adminCode: code }); }}>Bugünkü xərcləri sıfırla</Button>
        <Button variant="outline" disabled={adminMutation.isPending} onClick={() => { const code = window.prompt("Admin təsdiq kodu"); if (code && window.confirm("Aylıq xərclər birdəfəlik silinsin? Arxivdə saxlanılmayacaq.")) adminMutation.mutate({ action: "archiveExpenses", period: "month", adminCode: code }); }}>Aylıq xərcləri sıfırla</Button>
      </div>
      <label>Xərcin adı</label><Input value={expenseTitle} onChange={event => setExpenseTitle(event.target.value)} placeholder="Məsələn: yanacaq, təmir" />
      <label>Məbləğ (AZN)</label><Input type="number" min="0.01" step="0.01" value={expenseAmount} onChange={event => setExpenseAmount(event.target.value)} placeholder="Məsələn: 30" />
      <Button onClick={() => expenseMutation.mutate({ title: expenseTitle.trim(), amount: Number(expenseAmount) })} disabled={expenseMutation.isPending || !counter.data?.openDay || expenseTitle.trim().length < 2 || !Number.isFinite(Number(expenseAmount)) || Number(expenseAmount) <= 0}>{expenseMutation.isPending ? "Yadda saxlanılır…" : "Xərci qeyd et"}</Button>
      {expenseMutation.isError && <p className={styles.error}>{expenseMutation.error.message}</p>}
      <h2 className={styles.subheading}>Son xərclər</h2>
      {pendingExpenses.map(expense => <div className={styles.sale} key={expense.localId}><div><strong>{expense.title} · Göndərilməyib</strong><small>{new Date(expense.createdAt).toLocaleString("az-AZ")} · Bu cihazda saxlanılıb</small></div><b>{expense.amount.toFixed(2)} AZN</b></div>)}
      {report.data?.expenses.map(expense => <div className={styles.sale} key={expense.id}><div><strong>{expense.title}</strong><small>{new Date(expense.createdAt).toLocaleString("az-AZ")} · {expense.employeeName}</small></div><div className={styles.saleActions}><b>{expense.amount.toFixed(2)} AZN</b><Button size="sm" variant="outline" disabled={adminMutation.isPending} onClick={() => { if (window.confirm(`${expense.title} adlı ${expense.amount.toFixed(2)} AZN xərci silmək istəyirsiniz?`)) adminMutation.mutate({ action: "deleteExpense", expenseId: Number(expense.id) }); }}>Sil</Button></div></div>)}
      {adminMessage && <p className={styles.success}>{adminMessage}</p>}{adminMutation.isError && <p className={styles.error}>{adminMutation.error.message}</p>}
    </section> : section === "catalog" && isAdmin ? <section className={styles.card}>
      <h2>Yeni attraksion əlavə et</h2>
      <p className={styles.note}>Attraksionları qruplara ayırın. Qrup adı hesabatda və satış seçimində görünəcək.</p>
      <label>Attraksion qrupu</label><Input value={newServiceCategory} onChange={event => setNewServiceCategory(event.target.value)} placeholder="Məsələn: Su idmanı" />
      <label>Attraksionun adı</label><Input value={newServiceName} onChange={event => setNewServiceName(event.target.value)} placeholder="Məsələn: Banan" />
      <label>Qiymətin vahidi</label><Input value={newServiceUnit} onChange={event => setNewServiceUnit(event.target.value)} placeholder="Məsələn: gediş, nəfər, 15 dəqiqə" />
      <label>Qiymət (AZN)</label><Input type="number" min="0" step="0.01" value={newServicePrice} onChange={event => setNewServicePrice(event.target.value)} placeholder="Məsələn: 25" />
      <Button onClick={() => adminMutation.mutate({ action: "createService", name: newServiceName.trim(), unit: newServiceUnit.trim(), category: newServiceCategory.trim(), price: Number(newServicePrice) })} disabled={adminMutation.isPending || newServiceName.trim().length < 2 || !newServiceUnit.trim() || !newServiceCategory.trim() || newServicePrice.trim() === "" || !Number.isFinite(Number(newServicePrice)) || Number(newServicePrice) < 0}>{adminMutation.isPending ? "Əlavə edilir…" : "Attraksionu yadda saxla"}</Button>
      {adminMessage && <p className={styles.success}>{adminMessage}</p>}{adminMutation.isError && <p className={styles.error}>{adminMutation.error.message}</p>}
      <h2 className={styles.subheading}>Mövcud attraksionlar</h2>
      {services.map(service => <div className={styles.adminRow} key={service.id}><label>{service.category} · {service.name} · {service.unit}</label><div className={styles.saleActions}><strong>{service.price.toFixed(2)} AZN</strong><Button size="sm" variant="outline" disabled={adminMutation.isPending} onClick={() => { if (window.confirm(`${service.name} attraksionunu satış siyahısından çıxarmaq istəyirsiniz? Köhnə satış qeydləri saxlanılacaq.`)) adminMutation.mutate({ action: "deleteService", serviceId: service.id }); }}>Sil</Button></div></div>)}
    </section> : section === "admin" && isAdmin ? <section className={styles.card}>
      <h2>Xidmət qiymətləri</h2>
      {services.map(service => <div className={styles.adminRow} key={service.id}><label>{service.name}</label><div className={styles.priceEdit}><Input type="number" min="0" step="0.01" value={priceDraft[service.id] ?? String(service.price)} onChange={event => setPriceDraft(old => ({ ...old, [service.id]: event.target.value }))} /><Button size="sm" onClick={() => adminMutation.mutate({ action: "price", serviceId: service.id, price: Number(priceDraft[service.id] ?? service.price) })}>Yadda saxla</Button></div></div>)}
      <h2 className={styles.subheading}>İşçi qeydiyyatı</h2>
      <p className={styles.note}>İşçini qeydiyyata almaq üçün adını, soyadını, loginini və giriş kodunu yazın. Qeydiyyatı yalnız Admin edə bilər; maksimum 10 işçi hesabı yaradılır.</p>
      <Button variant={registrationOpen ? "outline" : "primary"} onClick={() => setRegistrationOpen(value => !value)}>{registrationOpen ? "Qeydiyyatı bağla" : "Qeydiyyatı aç"}</Button>
      {registrationOpen && <>
        <label>Ad</label><Input value={employeeFirstName} onChange={event => setEmployeeFirstName(event.target.value)} placeholder="İşçinin adı" />
        <label>Soyad</label><Input value={employeeLastName} onChange={event => setEmployeeLastName(event.target.value)} placeholder="İşçinin soyadı" />
        <label>İşçinin login adı</label><Input value={employeeLogin} onChange={event => setEmployeeLogin(event.target.value)} placeholder="Məsələn: isci1" autoComplete="off" />
        <label>İşçinin giriş kodu</label><Input type="password" value={employeePassword} onChange={event => setEmployeePassword(event.target.value)} placeholder="Ən azı 6 simvol" autoComplete="new-password" />
        <Button onClick={() => adminMutation.mutate({ action: "employee", firstName: employeeFirstName.trim(), lastName: employeeLastName.trim(), login: employeeLogin.trim(), password: employeePassword })} disabled={adminMutation.isPending || !employeeFirstName.trim() || !employeeLastName.trim() || employeeLogin.trim().length < 3 || employeePassword.length < 6}>{adminMutation.isPending ? "Qeydiyyata alınır…" : "Qeydiyyata al"}</Button>
      </>}
      <h2 className={styles.subheading}>İşçilərin hesablarını idarə et</h2>
      <p className={styles.note}>İşçini sildikdə onun hesaba girişi bağlanır. Əvvəlki satış qeydləri hesabatlarda qalır.</p>
      {(counter.data?.employees ?? []).map(employee => <div className={styles.adminRow} key={`remove-${employee.id}`}><label>{employee.displayName}</label><Button size="sm" variant="outline" disabled={adminMutation.isPending} onClick={() => { if (window.confirm(`${employee.displayName} işçisinin hesabını silmək istəyirsiniz? Onun köhnə satışları saxlanılacaq.`)) adminMutation.mutate({ action: "deleteEmployee", employeeId: employee.id }); }}>İşçini sil</Button></div>)}
      <h2 className={styles.subheading}>Günü idarə etmək icazəsi</h2>
      <p className={styles.note}>Yalnız bir işçiyə günü açıb-bağlamaq icazəsi verilə bilər. Bu icazə hesabat, silmə və qiymət dəyişmə hüququ vermir.</p>
      {(counter.data?.employees ?? []).map(employee => <div className={styles.adminRow} key={employee.id}><label>{employee.displayName}</label><Button size="sm" variant={employee.canManageWorkday ? "primary" : "outline"} disabled={adminMutation.isPending} onClick={() => adminMutation.mutate({ action: "workdayPermission", employeeId: employee.id, enabled: !employee.canManageWorkday })}>{employee.canManageWorkday ? "Gün idarəetmə icazəsi var" : "Gün açıb-bağlama icazəsi ver"}</Button></div>)}
      {adminMessage && <p className={styles.success}>{adminMessage}</p>}{adminMutation.isError && <p className={styles.error}>{adminMutation.error.message}</p>}
    </section> : <section className={styles.card}><p className={styles.note}>Bu bölməyə giriş icazəniz yoxdur.</p></section>}
  </main>;
}
  316