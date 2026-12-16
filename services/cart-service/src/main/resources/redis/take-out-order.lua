-- Remembers the order and takes its items out, both or none. So a repeated message changes nothing.
local cart, order = KEYS[1], KEYS[2]

if not redis.call('SET', order, 'done', 'NX', 'EX', ARGV[1]) then
  return 0
end

for i = 2, #ARGV, 2 do
  local product, bought = ARGV[i], tonumber(ARGV[i + 1])
  local in_cart = tonumber(redis.call('HGET', cart, product) or '0')
  if in_cart > bought then
    redis.call('HSET', cart, product, in_cart - bought)
  else
    redis.call('HDEL', cart, product)
  end
end
return 1
