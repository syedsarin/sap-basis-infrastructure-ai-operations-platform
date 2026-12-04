import {
  ResponsiveContainer,
  AreaChart,
  Area,
  CartesianGrid,
  XAxis,
  YAxis,
  Tooltip,
} from "recharts";

export default function MetricAreaChart({
  data = [],
  dataKey = "value",
  xKey = "label",
  color = "#2563EB",
  unit = "%",
  height = 104,
  emptyText = "Waiting for live telemetry snapshots",
}) {
  const safeId = `grad-${color.replace(/[^a-zA-Z0-9]/g, "")}`;

  if (!data || data.length === 0) {
    return (
      <div
        style={{ height }}
        className="w-full rounded border border-dashed border-slate-200 bg-white/70 flex items-center justify-center text-[11px] font-mono text-slate-400 px-3 text-center"
      >
        {emptyText}
      </div>
    );
  }

  return (
    <div style={{ width: "100%", height }}>
      <ResponsiveContainer width="100%" height="100%">
        <AreaChart data={data} margin={{ top: 6, right: 6, left: -24, bottom: 0 }}>
          <defs>
            <linearGradient id={safeId} x1="0" y1="0" x2="0" y2="1">
              <stop offset="0%" stopColor={color} stopOpacity={0.2} />
              <stop offset="100%" stopColor={color} stopOpacity={0.02} />
            </linearGradient>
          </defs>
          <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" vertical={false} />
          <XAxis
            dataKey={xKey}
            tick={{ fontSize: 10, fill: "#94A3B8", fontFamily: "monospace" }}
            axisLine={false}
            tickLine={false}
            interval="preserveStartEnd"
          />
          <YAxis
            domain={[0, "auto"]}
            tick={{ fontSize: 10, fill: "#94A3B8", fontFamily: "monospace" }}
            axisLine={false}
            tickLine={false}
            width={36}
          />
          <Tooltip
            contentStyle={{
              backgroundColor: "#0F172A",
              border: "1px solid #1E293B",
              borderRadius: "6px",
              fontSize: "11px",
              color: "#F8FAFC",
              fontFamily: "monospace",
            }}
            formatter={(val) => [`${val}${unit}`, "Value"]}
          />
          <Area
            type="monotone"
            dataKey={dataKey}
            stroke={color}
            strokeWidth={2}
            fill={`url(#${safeId})`}
            dot={{ r: 2.5, fill: "#FFFFFF", stroke: color, strokeWidth: 1.5 }}
            activeDot={{ r: 4, fill: color, stroke: "#FFFFFF", strokeWidth: 2 }}
          />
        </AreaChart>
      </ResponsiveContainer>
    </div>
  );
}
