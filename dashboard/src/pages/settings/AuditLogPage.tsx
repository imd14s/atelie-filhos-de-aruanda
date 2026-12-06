import { useEffect, useState, useCallback, useRef } from 'react';
import { Copy, X } from 'lucide-react';
import { AuditService } from '../../services/AuditService';
import type { AuditLog } from '../../types/audit';

/** Quantidade de logs buscada a cada página da rolagem infinita. */
const PAGE_SIZE = 20;

/** Distância (px) do fim da lista a partir da qual a próxima página é carregada. */
const SCROLL_THRESHOLD = 80;

export function AuditLogPage() {
  const [logs, setLogs] = useState<AuditLog[]>([]);
  const [loading, setLoading] = useState(true);
  const [isFetchingNextPage, setIsFetchingNextPage] = useState(false);
  const [page, setPage] = useState(0);
  const [hasMore, setHasMore] = useState(false);
  const [loadError, setLoadError] = useState(false);
  const [filterAction, setFilterAction] = useState('');
  const [filterResource, setFilterResource] = useState('');
  const [filterPerformedBy, setFilterPerformedBy] = useState('');
  const [startDate, setStartDate] = useState('');
  const [endDate, setEndDate] = useState('');
  const [selectedLog, setSelectedLog] = useState<AuditLog | null>(null);
  const [copied, setCopied] = useState(false);
  const requestSequence = useRef(0);

  /**
   * Busca uma página de logs com os filtros atuais.
   *
   * Cada chamada recebe um número de sequência; respostas de chamadas antigas
   * (filtro alterado no meio do caminho) são descartadas para não misturar resultados.
   *
   * @param pageNumber índice da página (0 = primeira)
   * @param reset quando verdadeiro, substitui a lista; senão, acrescenta ao final
   */
  const loadLogs = useCallback(async (pageNumber: number, reset: boolean) => {
    const requestId = ++requestSequence.current;
    if (reset) {
      setLoading(true);
    } else {
      setIsFetchingNextPage(true);
    }
    setLoadError(false);
    try {
      const data = await AuditService.getAll({
        action: filterAction || undefined,
        resource: filterResource || undefined,
        performedBy: filterPerformedBy || undefined,
        startDate: startDate || undefined,
        endDate: endDate || undefined,
        page: pageNumber,
        size: PAGE_SIZE
      });
      if (requestId !== requestSequence.current) {
        return;
      }
      setLogs((previous) => (reset ? data : [...previous, ...data]));
      setHasMore(data.length === PAGE_SIZE);
      setPage(pageNumber);
    } catch (error) {
      if (requestId !== requestSequence.current) {
        return;
      }
      console.error('Erro ao carregar logs', error);
      setLoadError(true);
      if (reset) {
        setLogs([]);
        setHasMore(false);
      }
    } finally {
      if (requestId === requestSequence.current) {
        setLoading(false);
        setIsFetchingNextPage(false);
      }
    }
  }, [filterAction, filterResource, filterPerformedBy, startDate, endDate]);

  /**
   * Carrega a próxima página, se houver e se nenhuma busca estiver em andamento.
   */
  const loadNextPage = useCallback(() => {
    if (!loading && !isFetchingNextPage && hasMore) {
      loadLogs(page + 1, false);
    }
  }, [loading, isFetchingNextPage, hasMore, loadLogs, page]);

  /**
   * Dispara a próxima página quando a rolagem da lista chega perto do fim.
   *
   * @param event evento de rolagem do contêiner da tabela
   */
  const handleScroll = (event: React.UIEvent<HTMLDivElement>) => {
    const { scrollTop, clientHeight, scrollHeight } = event.currentTarget;
    if (scrollHeight - scrollTop <= clientHeight + SCROLL_THRESHOLD) {
      loadNextPage();
    }
  };

    useEffect(() => {
        loadLogs(0, true);
    }, [loadLogs]);

    return (
        <div className="space-y-6">
<div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
  <div>
    <h1 data-testid="audit-title" className="text-2xl font-bold text-gray-800">Auditoria</h1>
    <p className="text-gray-500">Histórico de ações e segurança · mais recentes primeiro · retenção de 90 dias</p>
  </div>
  <div className="flex flex-wrap items-center gap-2 sm:gap-4">
    <div className="flex flex-wrap items-center gap-2">
      <label className="text-xs font-bold text-gray-500 uppercase">Período:</label>
<input
  type="date"
  name="startDate"
  data-testid="audit-startDate"
  value={startDate}
      onChange={(event) => setStartDate(event.target.value)}
  className="w-full p-2 border rounded-lg bg-white text-sm outline-none focus:ring-2 focus:ring-indigo-500 sm:w-auto"
/>
      <span className="text-gray-400">até</span>
<input
  type="date"
  name="endDate"
  data-testid="audit-endDate"
  value={endDate}
      onChange={(event) => setEndDate(event.target.value)}
  className="w-full p-2 border rounded-lg bg-white text-sm outline-none focus:ring-2 focus:ring-indigo-500 sm:w-auto"
/>
    </div>
<select
  name="action"
  data-testid="audit-action"
  value={filterAction}
      onChange={(event) => setFilterAction(event.target.value)}
  className="w-full p-2 border rounded-lg bg-white text-sm outline-none focus:ring-2 focus:ring-indigo-500 sm:w-auto"
>
      <option value="">Todas as Ações</option>
      <option value="CREATE">Criar</option>
      <option value="UPDATE">Atualizar</option>
      <option value="DELETE">Deletar</option>
      <option value="LOGIN">Login</option>
      <option value="ERROR">Erro do Sistema</option>
      <option value="WARN">Aviso</option>
      <option value="INFO">Informação</option>
    </select>
    <input
      type="text"
      name="resource"
      data-testid="audit-resource"
      placeholder="Recurso"
      value={filterResource}
      onChange={(event) => setFilterResource(event.target.value)}
      className="w-full p-2 border rounded-lg bg-white text-sm outline-none focus:ring-2 focus:ring-indigo-500 sm:w-auto"
    />
    <input
      type="text"
      name="performedBy"
      data-testid="audit-performedBy"
      placeholder="Usuário"
      value={filterPerformedBy}
      onChange={(event) => setFilterPerformedBy(event.target.value)}
      className="w-full p-2 border rounded-lg bg-white text-sm outline-none focus:ring-2 focus:ring-indigo-500 sm:w-auto"
    />
  </div>
</div>

            {loadError && (
                <div role="alert" data-testid="audit-load-error" className="rounded-lg border border-red-200 bg-red-50 p-3 text-sm text-red-700">
                    Não foi possível carregar os logs com esses filtros. Tente novamente.
                </div>
            )}

            <div
                data-testid="audit-scroll"
                onScroll={handleScroll}
                className="bg-white rounded-xl shadow-sm border border-gray-100 overflow-x-auto overflow-y-auto max-h-[calc(100dvh-260px)]"
            >
                {loading ? (
                    <div className="p-8 text-center text-gray-500">Carregando logs...</div>
                ) : (
                    <table className="w-full min-w-[720px] text-left">
                        <thead className="sticky top-0 z-10 bg-gray-50 border-b">
                            <tr>
                                <th className="p-4 text-sm font-semibold text-gray-600">Ação</th>
                                <th className="p-4 text-sm font-semibold text-gray-600">Recurso</th>
                                <th className="p-4 text-sm font-semibold text-gray-600">Detalhes</th>
                                <th className="p-4 text-sm font-semibold text-gray-600">Autor</th>
                                <th className="p-4 text-sm font-semibold text-gray-600">E-mail</th>
                                <th className="p-4 text-sm font-semibold text-gray-600">Telefone</th>
                                <th className="p-4 text-sm font-semibold text-gray-600">Data</th>
                            </tr>
                        </thead>
                        <tbody className="divide-y divide-gray-100">
                            {logs.length === 0 ? (
                                <tr>
                                    <td colSpan={7} className="p-8 text-center text-gray-500 italic">
                                        Nenhum registro de auditoria encontrado.
                                    </td>
                                </tr>
                            ) : (
                                logs.map((log) => (
                                    <tr
                                        key={log.id}
                                        className="hover:bg-gray-50 transition text-sm cursor-pointer"
                                        onClick={() => {
                                            setSelectedLog(log);
                                            setCopied(false);
                                        }}
                                    >
                                        <td className="p-4 font-bold text-gray-700">{log.action}</td>
                                        <td className="p-4 text-gray-600 truncate max-w-xs">{log.resource}</td>
                                        <td className="p-4 text-gray-600 truncate max-w-md" title={log.details}>
                                            {log.details}
                                        </td>
                                        <td className="p-4 text-gray-800">{log.performedBy?.name || 'Sistema'}</td>
                                        <td className="p-4 text-gray-600 truncate max-w-xs">
                                            {log.performedBy?.email && log.performedBy.email !== 'N/A' ? log.performedBy.email : '—'}
                                        </td>
                                        <td className="p-4 text-gray-600">
                                            {log.performedBy?.phone && log.performedBy.phone !== 'N/A' ? log.performedBy.phone : '—'}
                                        </td>
                                        <td className="p-4 text-gray-500">
                                            {new Date(log.timestamp).toLocaleString()}
                                        </td>
                                    </tr>
                                ))
                            )}
                        </tbody>
                    </table>
                )}
                {isFetchingNextPage && (
                    <div className="flex items-center justify-center gap-2 py-4">
                        <span className="h-5 w-5 animate-spin rounded-full border-2 border-indigo-600 border-t-transparent" />
                        <span className="text-sm text-gray-500">Carregando mais logs...</span>
                    </div>
                )}
                {!loading && !isFetchingNextPage && hasMore && (
                    <button
                        type="button"
                        data-testid="audit-load-more"
                        onClick={loadNextPage}
                        className="flex min-h-[44px] w-full items-center justify-center border-t border-gray-100 bg-white px-4 py-2 text-sm font-bold text-indigo-600 transition-colors hover:bg-gray-50 active:bg-gray-100"
                    >
                        Carregar mais logs
                    </button>
                )}
            </div>

            {selectedLog && (
                <div
                    className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4"
                    onClick={() => setSelectedLog(null)}
                >
                    <div
                        className="bg-white rounded-xl shadow-xl w-full max-w-3xl max-h-[80vh] flex flex-col"
                        onClick={(event) => event.stopPropagation()}
                    >
                        <div className="flex items-center justify-between p-4 border-b">
                            <div className="flex items-center gap-2">
                                <button
                                    type="button"
                                    onClick={async () => {
                                        try {
                                            await navigator.clipboard.writeText(selectedLog.details);
                                            setCopied(true);
                                        } catch {
                                            setCopied(false);
                                        }
                                    }}
                                    className="p-2 rounded-lg hover:bg-gray-100 text-gray-600"
                                    title="Copiar log completo"
                                >
                                    <Copy size={18} />
                                </button>
                                {copied && <span className="text-xs text-green-600">Copiado!</span>}
                            </div>
                            <button
                                type="button"
                                onClick={() => setSelectedLog(null)}
                                className="p-2 rounded-lg hover:bg-gray-100 text-gray-600"
                                title="Fechar"
                            >
                                <X size={18} />
                            </button>
                        </div>
                        <div className="p-4 overflow-y-auto">
                            <div className="text-xs text-gray-500 mb-2">
                                {selectedLog.action} • {selectedLog.resource} •{' '}
                                {new Date(selectedLog.timestamp).toLocaleString()}
                            </div>
                            <div className="bg-gray-50 rounded-lg p-3 mb-3 text-sm">
                                <div className="font-semibold text-gray-700 mb-1">Contato</div>
                                <div>Nome: {selectedLog.performedBy?.name || 'Usuário anônimo'}</div>
                                <div>E-mail: {selectedLog.performedBy?.email && selectedLog.performedBy.email !== 'N/A' ? selectedLog.performedBy.email : '—'}</div>
                                <div>Telefone: {selectedLog.performedBy?.phone && selectedLog.performedBy.phone !== 'N/A' ? selectedLog.performedBy.phone : '—'}</div>
                                <div>ID: {selectedLog.performedBy?.id || '—'}</div>
                            </div>
                            <pre className="whitespace-pre-wrap break-words text-sm text-gray-800 font-mono">
                                {selectedLog.details}
                            </pre>
                        </div>
                    </div>
                </div>
            )}
        </div>
    );
}
